package com.creatordash.analytics;

import com.creatordash.analytics.dto.AnalyticsDtos.ActivityItem;
import com.creatordash.analytics.dto.AnalyticsDtos.BestLivestream;
import com.creatordash.analytics.dto.AnalyticsDtos.BestVideo;
import com.creatordash.analytics.dto.AnalyticsDtos.CategoryPerformanceResponse;
import com.creatordash.analytics.dto.AnalyticsDtos.FormatSummary;
import com.creatordash.analytics.dto.AnalyticsDtos.GroupPerformance;
import com.creatordash.analytics.dto.AnalyticsDtos.PeriodStats;
import com.creatordash.analytics.dto.AnalyticsDtos.StreamGroupPerformance;
import com.creatordash.analytics.dto.AnalyticsDtos.StreamViewersPoint;
import com.creatordash.analytics.dto.AnalyticsDtos.SummaryResponse;
import com.creatordash.analytics.dto.AnalyticsDtos.TimeSeriesPoint;
import com.creatordash.analytics.dto.AnalyticsDtos.VideosVsStreamsResponse;
import com.creatordash.common.Metrics;
import com.creatordash.follower.FollowerSnapshot;
import com.creatordash.follower.FollowerSnapshotRepository;
import com.creatordash.livestream.Livestream;
import com.creatordash.livestream.LivestreamRepository;
import com.creatordash.user.UserService;
import com.creatordash.video.Video;
import com.creatordash.video.VideoRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes all dashboard and analytics aggregations in memory for the
 * requested date range. Data volumes are per-user manual entries, so loading
 * one user's range and aggregating in Java keeps the logic testable; heavy
 * SQL aggregation can be introduced later if data volume demands it.
 */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    /** Below this many entries a group is flagged as too small for conclusions. */
    static final int LOW_SAMPLE_THRESHOLD = 3;

    private final VideoRepository videoRepository;
    private final LivestreamRepository livestreamRepository;
    private final FollowerSnapshotRepository snapshotRepository;
    private final UserService userService;

    public AnalyticsService(VideoRepository videoRepository,
                            LivestreamRepository livestreamRepository,
                            FollowerSnapshotRepository snapshotRepository,
                            UserService userService) {
        this.videoRepository = videoRepository;
        this.livestreamRepository = livestreamRepository;
        this.snapshotRepository = snapshotRepository;
        this.userService = userService;
    }

    public SummaryResponse summary(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        List<Video> videos = videosInRange(userId, from, to, zone);
        List<Livestream> streams = livestreamRepository.findAllInRange(userId, from, to);

        long rangeDays = to.toEpochDay() - from.toEpochDay() + 1;
        LocalDate previousFrom = from.minusDays(rangeDays);
        LocalDate previousTo = from.minusDays(1);
        List<Video> previousVideos = videosInRange(userId, previousFrom, previousTo, zone);
        List<Livestream> previousStreams = livestreamRepository.findAllInRange(userId, previousFrom, previousTo);

        Integer totalFollowers = snapshotRepository
                .findFirstByUserIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(userId, to)
                .map(FollowerSnapshot::getFollowerCount)
                .orElse(null);

        return new SummaryResponse(
                totalFollowers,
                periodStats(userId, videos, streams, from, to),
                periodStats(userId, previousVideos, previousStreams, previousFrom, previousTo),
                bestVideo(videos),
                bestLivestream(streams),
                recentActivity(videos, streams, zone));
    }

    public List<TimeSeriesPoint> followerGrowth(UUID userId, LocalDate from, LocalDate to) {
        return snapshotRepository
                .findAllByUserIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(userId, from, to).stream()
                .map(s -> new TimeSeriesPoint(s.getSnapshotDate(), s.getFollowerCount()))
                .toList();
    }

    public List<TimeSeriesPoint> viewsByDate(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        Map<LocalDate, Long> byDate = new TreeMap<>();
        for (Video video : videosInRange(userId, from, to, zone)) {
            LocalDate date = LocalDate.ofInstant(video.getPublishedAt(), zone);
            byDate.merge(date, Metrics.zero(video.getViews()), Long::sum);
        }
        return byDate.entrySet().stream()
                .map(entry -> new TimeSeriesPoint(entry.getKey(), entry.getValue()))
                .toList();
    }

    public List<TimeSeriesPoint> engagementRateByDate(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        Map<LocalDate, List<Video>> byDate = new TreeMap<>();
        for (Video video : videosInRange(userId, from, to, zone)) {
            byDate.computeIfAbsent(LocalDate.ofInstant(video.getPublishedAt(), zone),
                    date -> new ArrayList<>()).add(video);
        }
        return byDate.entrySet().stream()
                .map(entry -> new TimeSeriesPoint(entry.getKey(), averageEngagementRate(entry.getValue())))
                .toList();
    }

    public List<StreamViewersPoint> streamViewerTrends(UUID userId, LocalDate from, LocalDate to) {
        Map<LocalDate, List<Livestream>> byDate = new TreeMap<>();
        for (Livestream stream : livestreamRepository.findAllInRange(userId, from, to)) {
            byDate.computeIfAbsent(stream.getStreamDate(), date -> new ArrayList<>()).add(stream);
        }
        return byDate.entrySet().stream()
                .map(entry -> new StreamViewersPoint(
                        entry.getKey(),
                        round2(entry.getValue().stream()
                                .filter(s -> s.getAverageViewers() != null)
                                .mapToInt(Livestream::getAverageViewers)
                                .average().orElse(0)),
                        entry.getValue().stream()
                                .filter(s -> s.getPeakViewers() != null)
                                .mapToInt(Livestream::getPeakViewers)
                                .max().orElse(0)))
                .toList();
    }

    public CategoryPerformanceResponse categoryPerformance(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        List<Video> videos = videosInRange(userId, from, to, zone);
        List<Livestream> streams = livestreamRepository.findAllInRange(userId, from, to);
        return new CategoryPerformanceResponse(
                groupVideos(videos, video -> normalizeGroup(video.getContentCategory())),
                groupVideos(videos, video -> normalizeGroup(video.getGame())),
                groupStreams(streams));
    }

    public List<GroupPerformance> performanceByDayOfWeek(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        return groupVideos(videosInRange(userId, from, to, zone),
                video -> LocalDate.ofInstant(video.getPublishedAt(), zone).getDayOfWeek().name()).stream()
                .sorted(Comparator.comparing(group -> DayOfWeek.valueOf(group.name())))
                .toList();
    }

    public List<GroupPerformance> performanceByPostingHour(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        return groupVideos(videosInRange(userId, from, to, zone),
                video -> String.format("%02d:00",
                        video.getPublishedAt().atZone(zone).getHour()));
    }

    public List<GroupPerformance> hashtagPerformance(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        Map<String, List<Video>> byHashtag = new LinkedHashMap<>();
        for (Video video : videosInRange(userId, from, to, zone)) {
            for (String hashtag : video.getHashtags()) {
                byHashtag.computeIfAbsent(hashtag, tag -> new ArrayList<>()).add(video);
            }
        }
        return byHashtag.entrySet().stream()
                .map(entry -> toGroupPerformance("#" + entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingDouble(GroupPerformance::averageViews).reversed())
                .limit(25)
                .toList();
    }

    public List<FormatSummary> formatPerformance(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        Map<String, List<Video>> byFormat = new LinkedHashMap<>();
        for (Video video : videosInRange(userId, from, to, zone)) {
            byFormat.computeIfAbsent(formatOf(video.getDurationSeconds()), f -> new ArrayList<>()).add(video);
        }
        return byFormat.entrySet().stream()
                .map(entry -> new FormatSummary(
                        entry.getKey(),
                        entry.getValue().size(),
                        round2(entry.getValue().stream().mapToLong(v -> Metrics.zero(v.getViews()))
                                .average().orElse(0)),
                        round4(averageEngagementRate(entry.getValue())),
                        entry.getValue().size() < LOW_SAMPLE_THRESHOLD))
                .sorted(Comparator.comparingDouble(FormatSummary::averageViews).reversed())
                .toList();
    }

    public VideosVsStreamsResponse videosVsStreams(UUID userId, LocalDate from, LocalDate to) {
        ZoneId zone = zoneOf(userId);
        List<Video> videos = videosInRange(userId, from, to, zone);
        List<Livestream> streams = livestreamRepository.findAllInRange(userId, from, to);
        return new VideosVsStreamsResponse(
                videos.size(),
                videos.stream().mapToLong(v -> Metrics.zero(v.getViews())).sum(),
                round4(averageEngagementRate(videos)),
                videos.stream().mapToLong(v -> Metrics.zero(v.getNewFollowers())).sum(),
                streams.size(),
                streams.stream().mapToLong(s -> s.getDurationMinutes() == null ? 0 : s.getDurationMinutes()).sum(),
                round2(streams.stream()
                        .filter(s -> s.getAverageViewers() != null)
                        .mapToInt(Livestream::getAverageViewers)
                        .average().orElse(0)),
                streams.stream().mapToLong(s -> Metrics.zero(s.getNewFollowers())).sum(),
                videos.size() < LOW_SAMPLE_THRESHOLD || streams.size() < LOW_SAMPLE_THRESHOLD);
    }

    PeriodStats periodStats(UUID userId, List<Video> videos, List<Livestream> streams,
                            LocalDate from, LocalDate to) {
        // Without a count from before the period, growth is measured from the first one
        // inside it; the followers someone already had are not a gain.
        int followerStart = snapshotRepository
                .findFirstByUserIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(userId, from.minusDays(1))
                .or(() -> snapshotRepository
                        .findFirstByUserIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(userId, from, to))
                .map(FollowerSnapshot::getFollowerCount).orElse(0);
        int followerEnd = snapshotRepository
                .findFirstByUserIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(userId, to)
                .map(FollowerSnapshot::getFollowerCount).orElse(followerStart);
        return new PeriodStats(
                videos.stream().mapToLong(v -> Metrics.zero(v.getViews())).sum(),
                videos.size(),
                streams.size(),
                streams.stream().mapToLong(s -> s.getDurationMinutes() == null ? 0 : s.getDurationMinutes()).sum(),
                round2(streams.stream()
                        .filter(s -> s.getAverageViewers() != null)
                        .mapToInt(Livestream::getAverageViewers)
                        .average().orElse(0)),
                streams.stream()
                        .filter(s -> s.getPeakViewers() != null)
                        .mapToInt(Livestream::getPeakViewers)
                        .max().orElse(0),
                round4(averageEngagementRate(videos)),
                followerEnd - followerStart);
    }

    private BestVideo bestVideo(List<Video> videos) {
        return videos.stream()
                .max(Comparator.comparingLong(v -> Metrics.zero(v.getViews())))
                .filter(v -> Metrics.zero(v.getViews()) > 0)
                .map(v -> new BestVideo(v.getId(), v.getTitle(), Metrics.zero(v.getViews()),
                        round4(engagementRate(v))))
                .orElse(null);
    }

    private BestLivestream bestLivestream(List<Livestream> streams) {
        return streams.stream()
                .filter(s -> s.getPeakViewers() != null)
                .max(Comparator.comparingInt(Livestream::getPeakViewers))
                .map(s -> new BestLivestream(s.getId(), s.getTitle(), s.getPeakViewers(), s.getStreamDate()))
                .orElse(null);
    }

    private List<ActivityItem> recentActivity(List<Video> videos, List<Livestream> streams, ZoneId zone) {
        List<ActivityItem> items = new ArrayList<>();
        for (Video video : videos) {
            items.add(new ActivityItem("VIDEO", video.getId(), video.getTitle(),
                    LocalDate.ofInstant(video.getPublishedAt(), zone)));
        }
        for (Livestream stream : streams) {
            items.add(new ActivityItem("LIVESTREAM", stream.getId(), stream.getTitle(), stream.getStreamDate()));
        }
        return items.stream()
                .sorted(Comparator.comparing(ActivityItem::date).reversed())
                .limit(8)
                .toList();
    }

    private List<GroupPerformance> groupVideos(List<Video> videos, Function<Video, String> classifier) {
        Map<String, List<Video>> groups = new LinkedHashMap<>();
        for (Video video : videos) {
            groups.computeIfAbsent(classifier.apply(video), key -> new ArrayList<>()).add(video);
        }
        return groups.entrySet().stream()
                .map(entry -> toGroupPerformance(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingDouble(GroupPerformance::averageViews).reversed())
                .toList();
    }

    private GroupPerformance toGroupPerformance(String name, List<Video> videos) {
        long totalViews = videos.stream().mapToLong(v -> Metrics.zero(v.getViews())).sum();
        return new GroupPerformance(
                name,
                videos.size(),
                totalViews,
                round2(videos.isEmpty() ? 0 : (double) totalViews / videos.size()),
                round4(averageEngagementRate(videos)),
                videos.size() < LOW_SAMPLE_THRESHOLD);
    }

    private List<StreamGroupPerformance> groupStreams(List<Livestream> streams) {
        Map<String, List<Livestream>> groups = new LinkedHashMap<>();
        for (Livestream stream : streams) {
            groups.computeIfAbsent(normalizeGroup(stream.getCategory()), key -> new ArrayList<>()).add(stream);
        }
        return groups.entrySet().stream()
                .map(entry -> new StreamGroupPerformance(
                        entry.getKey(),
                        entry.getValue().size(),
                        round2(entry.getValue().stream()
                                .filter(s -> s.getAverageViewers() != null)
                                .mapToInt(Livestream::getAverageViewers)
                                .average().orElse(0)),
                        entry.getValue().stream()
                                .filter(s -> s.getPeakViewers() != null)
                                .mapToInt(Livestream::getPeakViewers)
                                .max().orElse(0),
                        entry.getValue().stream()
                                .mapToLong(s -> s.getDurationMinutes() == null ? 0 : s.getDurationMinutes())
                                .sum(),
                        entry.getValue().size() < LOW_SAMPLE_THRESHOLD))
                .sorted(Comparator.comparingDouble(StreamGroupPerformance::averageViewers).reversed())
                .toList();
    }

    /** Mean of per-video engagement rates, ignoring videos without views. */
    double averageEngagementRate(List<Video> videos) {
        return videos.stream()
                .filter(video -> Metrics.zero(video.getViews()) > 0)
                .mapToDouble(this::engagementRate)
                .average()
                .orElse(0);
    }

    private double engagementRate(Video video) {
        return Metrics.engagementRate(
                Metrics.engagementCount(video.getLikes(), video.getComments(), video.getShares(), video.getSaves()),
                video.getViews());
    }

    private List<Video> videosInRange(UUID userId, LocalDate from, LocalDate to, ZoneId zone) {
        return videoRepository.findAllInRange(userId,
                from.atStartOfDay(zone).toInstant(),
                to.plusDays(1).atStartOfDay(zone).toInstant());
    }

    private ZoneId zoneOf(UUID userId) {
        return userService.zoneOf(userService.getUser(userId));
    }

    private String formatOf(Integer durationSeconds) {
        if (durationSeconds == null) {
            return "Unknown length";
        }
        if (durationSeconds < 60) {
            return "Short (<1 min)";
        }
        if (durationSeconds <= 180) {
            return "Medium (1-3 min)";
        }
        return "Long (>3 min)";
    }

    private String normalizeGroup(String value) {
        return value == null || value.isBlank() ? "Uncategorized" : value.trim();
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
