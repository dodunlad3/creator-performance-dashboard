package com.creatordash.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.creatordash.analytics.dto.AnalyticsDtos.GroupPerformance;
import com.creatordash.analytics.dto.AnalyticsDtos.PeriodStats;
import com.creatordash.analytics.dto.AnalyticsDtos.SummaryResponse;
import com.creatordash.common.Platform;
import com.creatordash.follower.FollowerSnapshot;
import com.creatordash.follower.FollowerSnapshotRepository;
import com.creatordash.livestream.Livestream;
import com.creatordash.livestream.LivestreamRepository;
import com.creatordash.user.User;
import com.creatordash.user.UserService;
import com.creatordash.video.Video;
import com.creatordash.video.VideoRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AnalyticsServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private LivestreamRepository livestreamRepository;

    @Mock
    private FollowerSnapshotRepository snapshotRepository;

    @Mock
    private UserService userService;

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService(videoRepository, livestreamRepository,
                snapshotRepository, userService);
        User user = new User("dan@example.com", "hash", "Dan");
        when(userService.getUser(USER_ID)).thenReturn(user);
        when(userService.zoneOf(user)).thenReturn(ZoneOffset.UTC);
    }

    private Video video(String title, String category, long views, int likes, int daysAgoFrom,
                        LocalDate from, List<String> hashtags, Integer durationSeconds) {
        Video video = new Video(USER_ID);
        video.setTitle(title);
        video.setPlatform(Platform.TIKTOK);
        video.setPublishedAt(from.plusDays(daysAgoFrom).atStartOfDay(ZoneOffset.UTC).toInstant()
                .plusSeconds(60 * 60 * 18));
        video.setContentCategory(category);
        video.setViews(views);
        video.setLikes(likes);
        video.setComments(0);
        video.setShares(0);
        video.setSaves(0);
        video.setDurationSeconds(durationSeconds);
        video.setHashtags(new java.util.LinkedHashSet<>(hashtags));
        return video;
    }

    private Livestream stream(String title, int avgViewers, int peakViewers, int durationMinutes,
                              LocalDate date) {
        Livestream stream = new Livestream(USER_ID);
        stream.setTitle(title);
        stream.setStreamDate(date);
        stream.setPlatform(Platform.TIKTOK);
        stream.setAverageViewers(avgViewers);
        stream.setPeakViewers(peakViewers);
        stream.setDurationMinutes(durationMinutes);
        return stream;
    }

    @Test
    @DisplayName("average engagement rate ignores videos with zero or missing views")
    void averageEngagementRateSkipsZeroViews() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        Video good = video("A", "Gaming", 1000, 100, 0, from, List.of(), 30);
        Video zeroViews = video("B", "Gaming", 0, 50, 1, from, List.of(), 30);

        double rate = analyticsService.averageEngagementRate(List.of(good, zeroViews));

        assertThat(rate).isEqualTo(0.1);
    }

    @Test
    @DisplayName("summary aggregates totals, best content and previous-period comparison")
    void summaryAggregates() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 7, 30);
        List<Video> videos = List.of(
                video("Small", "Gaming", 1000, 100, 0, from, List.of("brawlhalla"), 30),
                video("Viral", "Anime", 20000, 1000, 5, from, List.of("anime"), 90));
        List<Livestream> streams = List.of(
                stream("Quiet stream", 20, 45, 120, from.plusDays(2)),
                stream("Big stream", 60, 150, 180, from.plusDays(9)));

        when(videoRepository.findAllInRange(eq(USER_ID), any(Instant.class), any(Instant.class)))
                .thenReturn(videos, List.of());
        when(livestreamRepository.findAllInRange(eq(USER_ID), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(streams, List.of());
        when(snapshotRepository.findFirstByUserIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(
                eq(USER_ID), any(LocalDate.class)))
                .thenAnswer(invocation -> {
                    LocalDate date = invocation.getArgument(1);
                    int count = date.isBefore(from) ? 1500 : 1800;
                    return Optional.of(new FollowerSnapshot(USER_ID, date, count));
                });

        SummaryResponse summary = analyticsService.summary(USER_ID, from, to);

        assertThat(summary.totalFollowers()).isEqualTo(1800);
        PeriodStats current = summary.current();
        assertThat(current.totalVideoViews()).isEqualTo(21000);
        assertThat(current.totalVideosPosted()).isEqualTo(2);
        assertThat(current.totalLivestreams()).isEqualTo(2);
        assertThat(current.totalStreamingMinutes()).isEqualTo(300);
        assertThat(current.averageLiveViewers()).isEqualTo(40.0);
        assertThat(current.peakLiveViewers()).isEqualTo(150);
        assertThat(current.followerChange()).isEqualTo(300);
        assertThat(summary.bestVideo().title()).isEqualTo("Viral");
        assertThat(summary.bestLivestream().title()).isEqualTo("Big stream");
        assertThat(summary.recentActivity()).isNotEmpty();
    }

    @Test
    @DisplayName("hashtag groups below the sample threshold are flagged as low sample")
    void hashtagLowSampleFlag() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 7, 30);
        List<Video> videos = List.of(
                video("A", "Gaming", 1000, 100, 0, from, List.of("brawlhalla"), 30),
                video("B", "Gaming", 3000, 200, 1, from, List.of("brawlhalla"), 30),
                video("C", "Gaming", 5000, 300, 2, from, List.of("brawlhalla", "rare"), 30));
        when(videoRepository.findAllInRange(eq(USER_ID), any(Instant.class), any(Instant.class)))
                .thenReturn(videos);

        List<GroupPerformance> hashtags = analyticsService.hashtagPerformance(USER_ID, from, to);

        GroupPerformance brawlhalla = hashtags.stream()
                .filter(g -> g.name().equals("#brawlhalla")).findFirst().orElseThrow();
        GroupPerformance rare = hashtags.stream()
                .filter(g -> g.name().equals("#rare")).findFirst().orElseThrow();
        assertThat(brawlhalla.count()).isEqualTo(3);
        assertThat(brawlhalla.lowSample()).isFalse();
        assertThat(rare.count()).isEqualTo(1);
        assertThat(rare.lowSample()).isTrue();
    }

    @Test
    @DisplayName("format buckets classify videos by duration")
    void formatBuckets() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 7, 30);
        List<Video> videos = List.of(
                video("Short", "Gaming", 1000, 100, 0, from, List.of(), 30),
                video("Medium", "Gaming", 2000, 100, 1, from, List.of(), 120),
                video("Long", "Gaming", 3000, 100, 2, from, List.of(), 400),
                video("Unknown", "Gaming", 4000, 100, 3, from, List.of(), null));
        when(videoRepository.findAllInRange(eq(USER_ID), any(Instant.class), any(Instant.class)))
                .thenReturn(videos);

        var formats = analyticsService.formatPerformance(USER_ID, from, to);

        assertThat(formats).extracting("format")
                .containsExactlyInAnyOrder("Short (<1 min)", "Medium (1-3 min)", "Long (>3 min)", "Unknown length");
    }

    @Test
    @DisplayName("summary handles a user with no data at all")
    void summaryEmpty() {
        LocalDate from = LocalDate.of(2026, 7, 1);
        LocalDate to = LocalDate.of(2026, 7, 30);
        when(videoRepository.findAllInRange(eq(USER_ID), any(Instant.class), any(Instant.class)))
                .thenReturn(List.of());
        when(livestreamRepository.findAllInRange(eq(USER_ID), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());
        when(snapshotRepository.findFirstByUserIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(
                eq(USER_ID), any(LocalDate.class)))
                .thenReturn(Optional.empty());

        SummaryResponse summary = analyticsService.summary(USER_ID, from, to);

        assertThat(summary.totalFollowers()).isNull();
        assertThat(summary.bestVideo()).isNull();
        assertThat(summary.bestLivestream()).isNull();
        assertThat(summary.current().averageEngagementRate()).isZero();
        assertThat(summary.recentActivity()).isEmpty();
    }
}
