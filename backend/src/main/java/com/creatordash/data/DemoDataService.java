package com.creatordash.data;

import com.creatordash.common.Platform;
import com.creatordash.follower.FollowerSnapshot;
import com.creatordash.follower.FollowerSnapshotRepository;
import com.creatordash.idea.ContentIdea;
import com.creatordash.idea.ContentIdeaRepository;
import com.creatordash.idea.IdeaPriority;
import com.creatordash.idea.IdeaStatus;
import com.creatordash.livestream.Livestream;
import com.creatordash.livestream.LivestreamRepository;
import com.creatordash.user.UserService;
import com.creatordash.video.Video;
import com.creatordash.video.VideoRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds a fictional gaming/tech creator's history so the dashboard can be
 * explored without entering data manually. Everything is flagged is_demo so
 * it can be removed with one action without touching real entries.
 */
@Service
public class DemoDataService {

    private final VideoRepository videoRepository;
    private final LivestreamRepository livestreamRepository;
    private final ContentIdeaRepository ideaRepository;
    private final FollowerSnapshotRepository snapshotRepository;
    private final UserService userService;

    public DemoDataService(VideoRepository videoRepository,
                           LivestreamRepository livestreamRepository,
                           ContentIdeaRepository ideaRepository,
                           FollowerSnapshotRepository snapshotRepository,
                           UserService userService) {
        this.videoRepository = videoRepository;
        this.livestreamRepository = livestreamRepository;
        this.ideaRepository = ideaRepository;
        this.snapshotRepository = snapshotRepository;
        this.userService = userService;
    }

    @Transactional
    public void seed(UUID userId) {
        clear(userId);
        Random random = new Random(42);
        // Hibernate runs inserts before deletes, so push the deletes out first or
        // re-seeding violates the one-snapshot-per-day constraint.
        snapshotRepository.flush();
        ZoneId zone = userService.zoneOf(userService.getUser(userId));
        LocalDate today = LocalDate.now(zone);
        seedFollowers(userId, today, random);
        seedStreams(userId, today, random);
        seedVideos(userId, today, zone, random);
        seedIdeas(userId, today);
    }

    @Transactional
    public void clear(UUID userId) {
        videoRepository.deleteAllByUserIdAndDemoTrue(userId);
        livestreamRepository.deleteAllByUserIdAndDemoTrue(userId);
        ideaRepository.deleteAllByUserIdAndDemoTrue(userId);
        snapshotRepository.deleteAllByUserIdAndDemoTrue(userId);
    }

    private void seedFollowers(UUID userId, LocalDate today, Random random) {
        // Only real snapshots are left at this point; never replace them.
        Set<LocalDate> realDates = snapshotRepository.findAllByUserIdOrderBySnapshotDateAsc(userId).stream()
                .map(FollowerSnapshot::getSnapshotDate)
                .collect(Collectors.toSet());
        int followers = 1240;
        for (int daysAgo = 60; daysAgo >= 0; daysAgo -= 2) {
            followers += 15 + random.nextInt(45);
            if (realDates.contains(today.minusDays(daysAgo))) {
                continue;
            }
            FollowerSnapshot snapshot =
                    new FollowerSnapshot(userId, today.minusDays(daysAgo), followers);
            snapshot.setDemo(true);
            snapshotRepository.save(snapshot);
        }
    }

    private void seedStreams(UUID userId, LocalDate today, Random random) {
        record StreamSeed(int daysAgo, String title, String category, LocalTime start, LocalTime end,
                          String notes, Set<String> tags) {
        }
        List<StreamSeed> seeds = List.of(
                new StreamSeed(56, "Brawlhalla ranked grind - road to Platinum", "Brawlhalla",
                        LocalTime.of(19, 0), LocalTime.of(21, 30),
                        "First stream back after a break. Chat was slow for the first hour.",
                        Set.of("brawlhalla", "ranked")),
                new StreamSeed(49, "Brawlhalla 1v1s with viewers", "Brawlhalla",
                        LocalTime.of(20, 0), LocalTime.of(22, 45),
                        "Viewer matches brought in a lot of chat activity.",
                        Set.of("brawlhalla", "viewer-games")),
                new StreamSeed(42, "Tech talk: building my first PC on stream", "Tech",
                        LocalTime.of(18, 30), LocalTime.of(21, 0),
                        "PC build stream. Overlay crashed once mid-build.",
                        Set.of("tech", "pcbuild")),
                new StreamSeed(35, "Brawlhalla tournament practice", "Brawlhalla",
                        LocalTime.of(19, 30), LocalTime.of(23, 0),
                        "Practicing for the weekend bracket. Best peak so far.",
                        Set.of("brawlhalla", "tournament")),
                new StreamSeed(28, "Anime tier list + Brawlhalla casuals", "Just Chatting",
                        LocalTime.of(20, 0), LocalTime.of(22, 30),
                        "Tier list segment did great, casuals after kept people around.",
                        Set.of("anime", "tierlist", "brawlhalla")),
                new StreamSeed(21, "Brawlhalla ranked - Diamond push", "Brawlhalla",
                        LocalTime.of(19, 0), LocalTime.of(22, 15),
                        "Hit a new rank on stream. Clip the final match.",
                        Set.of("brawlhalla", "ranked")),
                new StreamSeed(14, "Late night Brawlhalla + Q&A", "Brawlhalla",
                        LocalTime.of(22, 0), LocalTime.of(0, 45),
                        "Late slot experiment. Smaller but very engaged audience.",
                        Set.of("brawlhalla", "qna")),
                new StreamSeed(10, "Reacting to new anime season + viewer games", "Just Chatting",
                        LocalTime.of(19, 0), LocalTime.of(21, 40),
                        "Seasonal anime talk pulled new viewers from the video side.",
                        Set.of("anime", "seasonal")),
                new StreamSeed(6, "Brawlhalla combo lab - teaching chat", "Brawlhalla",
                        LocalTime.of(18, 0), LocalTime.of(20, 30),
                        "Teaching format worked well, lots of questions.",
                        Set.of("brawlhalla", "tutorial")),
                new StreamSeed(2, "Weekend Brawlhalla ranked marathon", "Brawlhalla",
                        LocalTime.of(15, 0), LocalTime.of(19, 30),
                        "Longest stream this month. Energy dipped near the end.",
                        Set.of("brawlhalla", "marathon")));

        for (StreamSeed seed : seeds) {
            Livestream stream = new Livestream(userId);
            stream.setTitle(seed.title());
            stream.setStreamDate(today.minusDays(seed.daysAgo()));
            stream.setStartTime(seed.start());
            stream.setEndTime(seed.end());
            stream.setDurationMinutes(com.creatordash.common.Metrics.durationMinutes(seed.start(), seed.end()));
            stream.setPlatform(Platform.TIKTOK);
            stream.setCategory(seed.category());
            int avg = 25 + random.nextInt(60);
            stream.setAverageViewers(avg);
            stream.setPeakViewers(avg + 15 + random.nextInt(80));
            stream.setNewFollowers(5 + random.nextInt(40));
            stream.setLikes(200 + random.nextInt(1800));
            stream.setGiftsRevenue(BigDecimal.valueOf(random.nextInt(4500), 2));
            stream.setNotes(seed.notes());
            stream.setTags(new java.util.LinkedHashSet<>(seed.tags()));
            stream.setDemo(true);
            livestreamRepository.save(stream);
        }
    }

    private void seedVideos(UUID userId, LocalDate today, ZoneId zone, Random random) {
        record VideoSeed(int daysAgo, int hour, String title, String category, String game,
                         int durationSeconds, Set<String> hashtags) {
        }
        List<VideoSeed> seeds = List.of(
                new VideoSeed(58, 17, "This Brawlhalla combo broke my opponent", "Gaming", "Brawlhalla",
                        34, Set.of("brawlhalla", "gaming", "combo")),
                new VideoSeed(54, 19, "Ranking every legend in Brawlhalla (part 1)", "Gaming", "Brawlhalla",
                        95, Set.of("brawlhalla", "tierlist")),
                new VideoSeed(50, 12, "3 settings every new PC owner should change", "Tech", null,
                        61, Set.of("tech", "pc", "tips")),
                new VideoSeed(47, 18, "When the ranked grind finally pays off", "Gaming", "Brawlhalla",
                        28, Set.of("brawlhalla", "ranked", "gaming")),
                new VideoSeed(43, 20, "My honest thoughts on this anime season", "Anime", null,
                        142, Set.of("anime", "seasonal", "review")),
                new VideoSeed(40, 16, "Budget PC build that actually performs", "Tech", null,
                        178, Set.of("tech", "pcbuild", "budget")),
                new VideoSeed(36, 19, "The clutch that saved my tournament run", "Gaming", "Brawlhalla",
                        41, Set.of("brawlhalla", "tournament", "clutch")),
                new VideoSeed(33, 13, "Why I switched my whole setup to this", "Tech", null,
                        88, Set.of("tech", "setup")),
                new VideoSeed(29, 18, "Anime openings that live in my head rent free", "Anime", null,
                        52, Set.of("anime", "music")),
                new VideoSeed(26, 20, "Brawlhalla mistakes every low elo player makes", "Gaming", "Brawlhalla",
                        112, Set.of("brawlhalla", "guide", "ranked")),
                new VideoSeed(22, 17, "I tested a viral tech tip so you don't have to", "Tech", null,
                        73, Set.of("tech", "mythbusting")),
                new VideoSeed(19, 21, "The most disrespectful win in Brawlhalla history", "Gaming", "Brawlhalla",
                        26, Set.of("brawlhalla", "funny", "gaming")),
                new VideoSeed(15, 19, "Anime characters who would main Brawlhalla", "Anime", "Brawlhalla",
                        66, Set.of("anime", "brawlhalla", "crossover")),
                new VideoSeed(12, 18, "Rating my viewers' gaming setups", "Tech", null,
                        124, Set.of("tech", "setup", "community")),
                new VideoSeed(9, 20, "This new Brawlhalla patch changes everything", "Gaming", "Brawlhalla",
                        97, Set.of("brawlhalla", "patch", "news")),
                new VideoSeed(7, 14, "Underrated anime you should watch this weekend", "Anime", null,
                        81, Set.of("anime", "recommendations")),
                new VideoSeed(4, 19, "Road to Diamond: the final match", "Gaming", "Brawlhalla",
                        45, Set.of("brawlhalla", "ranked", "diamond")),
                new VideoSeed(1, 18, "My streaming setup tour (2026 edition)", "Tech", null,
                        156, Set.of("tech", "setup", "streaming")));

        for (VideoSeed seed : seeds) {
            Video video = new Video(userId);
            video.setTitle(seed.title());
            video.setPlatform(Platform.TIKTOK);
            Instant publishedAt = today.minusDays(seed.daysAgo())
                    .atTime(seed.hour(), 15).atZone(zone).toInstant();
            video.setPublishedAt(publishedAt);
            video.setContentCategory(seed.category());
            video.setGame(seed.game());
            long views = 800 + random.nextInt(24000);
            video.setViews(views);
            video.setLikes((int) (views * (0.06 + random.nextDouble() * 0.08)));
            video.setComments((int) (views * (0.004 + random.nextDouble() * 0.01)));
            video.setShares((int) (views * (0.002 + random.nextDouble() * 0.008)));
            video.setSaves((int) (views * (0.003 + random.nextDouble() * 0.01)));
            video.setNewFollowers((int) (views * (0.001 + random.nextDouble() * 0.006)));
            video.setDurationSeconds(seed.durationSeconds());
            video.setCaption(seed.title());
            video.setHashtags(new java.util.LinkedHashSet<>(seed.hashtags()));
            video.setDemo(true);
            videoRepository.save(video);
        }
    }

    private void seedIdeas(UUID userId, LocalDate today) {
        record IdeaSeed(String title, IdeaStatus status, String category, IdeaPriority priority,
                        Integer daysAhead, String notes) {
        }
        List<IdeaSeed> seeds = List.of(
                new IdeaSeed("Brawlhalla 0 to Diamond speedrun series", IdeaStatus.IDEA, "Gaming",
                        IdeaPriority.HIGH, 14, "Multi-part series, one video per rank."),
                new IdeaSeed("React to my oldest clips", IdeaStatus.IDEA, "Gaming",
                        IdeaPriority.LOW, null, "Good filler content for a slow week."),
                new IdeaSeed("Anime x gaming crossover tier list", IdeaStatus.PLANNED, "Anime",
                        IdeaPriority.MEDIUM, 7, "Follow-up to the last tier list that did well."),
                new IdeaSeed("Full streaming setup guide for beginners", IdeaStatus.RECORDING, "Tech",
                        IdeaPriority.HIGH, 5, "Half the b-roll is already shot."),
                new IdeaSeed("Brawlhalla patch notes breakdown", IdeaStatus.EDITING, "Gaming",
                        IdeaPriority.HIGH, 2, "Needs captions and a thumbnail."),
                new IdeaSeed("My top 5 anime this season", IdeaStatus.READY, "Anime",
                        IdeaPriority.MEDIUM, 1, "Scheduled for the weekend slot."),
                new IdeaSeed("Why I almost quit streaming", IdeaStatus.PUBLISHED, "Just Chatting",
                        IdeaPriority.MEDIUM, null, "Posted last month; strong comments."),
                new IdeaSeed("Speedrunning a PC build under 30 minutes", IdeaStatus.ARCHIVED, "Tech",
                        IdeaPriority.LOW, null, "Too risky to film alone; revisit later."));

        for (IdeaSeed seed : seeds) {
            ContentIdea idea = new ContentIdea(userId);
            idea.setTitle(seed.title());
            idea.setStatus(seed.status());
            idea.setCategory(seed.category());
            idea.setTargetPlatform(Platform.TIKTOK);
            idea.setPriority(seed.priority());
            if (seed.daysAhead() != null) {
                idea.setPlannedPublishDate(today.plusDays(seed.daysAhead()));
            }
            idea.setNotes(seed.notes());
            idea.setDemo(true);
            ideaRepository.save(idea);
        }
    }
}
