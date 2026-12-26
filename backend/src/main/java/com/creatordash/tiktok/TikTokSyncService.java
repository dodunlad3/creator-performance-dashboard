package com.creatordash.tiktok;

import com.creatordash.common.Platform;
import com.creatordash.follower.FollowerSnapshot;
import com.creatordash.follower.FollowerSnapshotRepository;
import com.creatordash.tiktok.TikTokApi.TikTokVideo;
import com.creatordash.tiktok.TikTokApi.UserInfo;
import com.creatordash.tiktok.TikTokApi.VideoPage;
import com.creatordash.tiktok.dto.SyncResultResponse;
import com.creatordash.user.UserService;
import com.creatordash.video.Video;
import com.creatordash.video.VideoRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Imports a connected TikTok account's video stats and current follower count.
 *
 * The Display API covers views/likes/comments/shares per video and the current
 * follower total. It does NOT expose saves, per-video new followers, or any
 * livestream analytics — those fields remain manual, and the sync never
 * overwrites manually entered values it doesn't know about.
 */
@Service
public class TikTokSyncService {

    private static final Pattern HASHTAG_PATTERN = Pattern.compile("#([\\p{L}\\p{N}_]+)");
    private static final int MAX_PAGES = 25;
    private static final int MAX_HASHTAG_LENGTH = 80;

    private final TikTokApi tikTokApi;
    private final TikTokConnectionService connectionService;
    private final VideoRepository videoRepository;
    private final FollowerSnapshotRepository snapshotRepository;
    private final UserService userService;

    public TikTokSyncService(TikTokApi tikTokApi,
                             TikTokConnectionService connectionService,
                             VideoRepository videoRepository,
                             FollowerSnapshotRepository snapshotRepository,
                             UserService userService) {
        this.tikTokApi = tikTokApi;
        this.connectionService = connectionService;
        this.videoRepository = videoRepository;
        this.snapshotRepository = snapshotRepository;
        this.userService = userService;
    }

    /**
     * A TikTok failure part-way through keeps what was already imported and, more
     * importantly, any refreshed OAuth tokens: TikTok may have retired the old ones.
     */
    @Transactional(noRollbackFor = TikTokApiException.class)
    public SyncResultResponse sync(UUID userId) {
        TikTokConnection connection = connectionService.getConnection(userId);
        String accessToken = connectionService.validAccessToken(connection);
        ZoneId zone = userService.zoneOf(userService.getUser(userId));

        int created = 0;
        int updated = 0;
        Long cursor = null;
        for (int page = 0; page < MAX_PAGES; page++) {
            VideoPage videoPage = tikTokApi.fetchVideos(accessToken, cursor);
            for (TikTokVideo tikTokVideo : videoPage.videos()) {
                if (upsertVideo(userId, tikTokVideo)) {
                    created++;
                } else {
                    updated++;
                }
            }
            if (!videoPage.hasMore() || videoPage.cursor() == null) {
                break;
            }
            cursor = videoPage.cursor();
        }

        Integer followerCount = null;
        UserInfo info = tikTokApi.fetchUserInfo(accessToken);
        if (info.followerCount() != null) {
            followerCount = info.followerCount();
            recordFollowerSnapshot(userId, LocalDate.now(zone), followerCount);
        }

        connection.setLastSyncAt(Instant.now());
        return new SyncResultResponse(created, updated, followerCount);
    }

    /**
     * @return true when a new video row was created, false when an existing
     * import was updated.
     */
    boolean upsertVideo(UUID userId, TikTokVideo tikTokVideo) {
        Video video = videoRepository.findByUserIdAndExternalId(userId, tikTokVideo.id()).orElse(null);
        boolean isNew = video == null;
        if (isNew) {
            video = new Video(userId);
            video.setExternalId(tikTokVideo.id());
            video.setPlatform(Platform.TIKTOK);
        }
        String title = firstNonBlank(tikTokVideo.title(), tikTokVideo.videoDescription(), "Untitled TikTok video");
        video.setTitle(truncate(title, 200));
        video.setPublishedAt(Instant.ofEpochSecond(
                tikTokVideo.createTime() == null ? Instant.now().getEpochSecond() : tikTokVideo.createTime()));
        video.setViews(tikTokVideo.viewCount());
        video.setLikes(tikTokVideo.likeCount());
        video.setComments(tikTokVideo.commentCount());
        video.setShares(tikTokVideo.shareCount());
        video.setDurationSeconds(tikTokVideo.duration());
        video.setVideoUrl(tikTokVideo.shareUrl());
        if (tikTokVideo.videoDescription() != null && !tikTokVideo.videoDescription().isBlank()) {
            video.setCaption(tikTokVideo.videoDescription());
            video.setHashtags(extractHashtags(tikTokVideo.videoDescription()));
        }
        // saves, newFollowers, game, contentCategory and notes are manual-only
        // fields the Display API doesn't provide; they are left untouched.
        videoRepository.save(video);
        return isNew;
    }

    static LinkedHashSet<String> extractHashtags(String text) {
        LinkedHashSet<String> hashtags = new LinkedHashSet<>();
        Matcher matcher = HASHTAG_PATTERN.matcher(text);
        while (matcher.find()) {
            String hashtag = matcher.group(1).toLowerCase();
            // Longer tags don't fit the column; the caption still has them in full.
            if (hashtag.length() <= MAX_HASHTAG_LENGTH) {
                hashtags.add(hashtag);
            }
        }
        return hashtags;
    }

    private void recordFollowerSnapshot(UUID userId, LocalDate date, int followerCount) {
        FollowerSnapshot snapshot = snapshotRepository.findByUserIdAndSnapshotDate(userId, date)
                .orElseGet(() -> snapshotRepository.save(new FollowerSnapshot(userId, date, followerCount)));
        snapshot.recordCount(followerCount);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
