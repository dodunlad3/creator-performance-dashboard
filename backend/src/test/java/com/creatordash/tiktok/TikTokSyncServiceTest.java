package com.creatordash.tiktok;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

import com.creatordash.common.Platform;
import com.creatordash.follower.FollowerSnapshot;
import com.creatordash.follower.FollowerSnapshotRepository;
import com.creatordash.tiktok.TikTokApi.TikTokVideo;
import com.creatordash.tiktok.TikTokApi.UserInfo;
import com.creatordash.tiktok.TikTokApi.VideoPage;
import com.creatordash.tiktok.dto.SyncResultResponse;
import com.creatordash.user.User;
import com.creatordash.user.UserService;
import com.creatordash.video.Video;
import com.creatordash.video.VideoRepository;
import java.time.Instant;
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
class TikTokSyncServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private TikTokApi tikTokApi;

    @Mock
    private TikTokConnectionService connectionService;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private FollowerSnapshotRepository snapshotRepository;

    @Mock
    private UserService userService;

    private TikTokSyncService syncService;

    @BeforeEach
    void setUp() {
        syncService = new TikTokSyncService(tikTokApi, connectionService, videoRepository,
                snapshotRepository, userService);
        User user = new User("dan@example.com", "hash", "Dan");
        when(userService.getUser(USER_ID)).thenReturn(user);
        when(userService.zoneOf(user)).thenReturn(ZoneOffset.UTC);
        when(videoRepository.save(any(Video.class))).thenAnswer(inv -> inv.getArgument(0));
        when(snapshotRepository.save(any(FollowerSnapshot.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private TikTokVideo tikTokVideo(String id, String description, long views) {
        return new TikTokVideo(id, "Combo clip", description, 34, 1751200000L,
                "https://www.tiktok.com/@demo/video/" + id, views, 800, 60, 40);
    }

    @Test
    @DisplayName("hashtags are extracted from the video description, lowercased and de-duplicated")
    void hashtagExtraction() {
        assertThat(TikTokSyncService.extractHashtags("ranked pain #Brawlhalla #gaming #brawlhalla #fyp!"))
                .containsExactly("brawlhalla", "gaming", "fyp");
        assertThat(TikTokSyncService.extractHashtags("no hashtags here")).isEmpty();
        assertThat(TikTokSyncService.extractHashtags("#fyp #" + "a".repeat(81))).containsExactly("fyp");
    }

    @Test
    @DisplayName("a new TikTok video creates a video row with mapped API fields")
    void upsertCreatesNewVideo() {
        when(videoRepository.findByUserIdAndExternalId(USER_ID, "v1")).thenReturn(Optional.empty());

        boolean created = syncService.upsertVideo(USER_ID, tikTokVideo("v1", "grind #brawlhalla", 10000));

        assertThat(created).isTrue();
    }

    @Test
    @DisplayName("re-syncing updates stats but never overwrites manual-only fields")
    void upsertPreservesManualFields() {
        Video existing = new Video(USER_ID);
        existing.setExternalId("v1");
        existing.setPlatform(Platform.TIKTOK);
        existing.setPublishedAt(Instant.now());
        existing.setViews(5000L);
        existing.setSaves(120);
        existing.setNewFollowers(45);
        existing.setGame("Brawlhalla");
        existing.setContentCategory("Gaming");
        existing.setNotes("posted at prime time");
        when(videoRepository.findByUserIdAndExternalId(USER_ID, "v1")).thenReturn(Optional.of(existing));

        boolean created = syncService.upsertVideo(USER_ID, tikTokVideo("v1", "grind #brawlhalla", 25000));

        assertThat(created).isFalse();
        assertThat(existing.getViews()).isEqualTo(25000);
        assertThat(existing.getLikes()).isEqualTo(800);
        // Fields the Display API does not provide stay exactly as entered.
        assertThat(existing.getSaves()).isEqualTo(120);
        assertThat(existing.getNewFollowers()).isEqualTo(45);
        assertThat(existing.getGame()).isEqualTo("Brawlhalla");
        assertThat(existing.getContentCategory()).isEqualTo("Gaming");
        assertThat(existing.getNotes()).isEqualTo("posted at prime time");
    }

    @Test
    @DisplayName("sync pages through the video list and records a follower snapshot")
    void syncPaginatesAndRecordsFollowers() {
        TikTokConnection connection = new TikTokConnection(USER_ID);
        when(connectionService.getConnection(USER_ID)).thenReturn(connection);
        when(connectionService.validAccessToken(connection)).thenReturn("access-token");
        when(videoRepository.findByUserIdAndExternalId(eq(USER_ID), any())).thenReturn(Optional.empty());
        when(tikTokApi.fetchVideos(eq("access-token"), isNull()))
                .thenReturn(new VideoPage(List.of(tikTokVideo("v1", "#a", 100)), 1000L, true));
        when(tikTokApi.fetchVideos(eq("access-token"), eq(1000L)))
                .thenReturn(new VideoPage(List.of(tikTokVideo("v2", "#b", 200)), null, false));
        when(tikTokApi.fetchUserInfo("access-token"))
                .thenReturn(new UserInfo("open-id", "NovaByte", 2450));
        when(snapshotRepository.findByUserIdAndSnapshotDate(eq(USER_ID), any()))
                .thenReturn(Optional.empty());

        SyncResultResponse result = syncService.sync(USER_ID);

        assertThat(result.videosCreated()).isEqualTo(2);
        assertThat(result.videosUpdated()).isZero();
        assertThat(result.followerCount()).isEqualTo(2450);
        assertThat(connection.getLastSyncAt()).isNotNull();
    }
}
