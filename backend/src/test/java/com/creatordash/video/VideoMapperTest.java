package com.creatordash.video;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.creatordash.common.Platform;
import com.creatordash.video.dto.VideoRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class VideoMapperTest {

    private static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

    private final VideoMapper mapper = new VideoMapper();

    private VideoRequest request() {
        return new VideoRequest("Combo video", Platform.TIKTOK,
                LocalDateTime.of(2026, 7, 1, 18, 30), "Gaming", "Brawlhalla",
                10000L, 800, 60, 40, 50, 25, 45, null, "caption",
                List.of("#Brawlhalla", " gaming ", "#", "brawlhalla"), null);
    }

    @Test
    @DisplayName("published time is converted from the user's zone to UTC")
    void publishedAtConvertedToUtc() {
        Video video = new Video(UUID.randomUUID());
        mapper.applyRequest(video, request(), NEW_YORK);
        // 18:30 in New York during DST is 22:30 UTC
        assertThat(video.getPublishedAt())
                .isEqualTo(LocalDateTime.of(2026, 7, 1, 18, 30).atZone(NEW_YORK).toInstant());
        var response = mapper.toResponse(video, NEW_YORK);
        assertThat(response.publishedAt()).isEqualTo(LocalDateTime.of(2026, 7, 1, 18, 30));
    }

    @Test
    @DisplayName("hashtags are normalized: no #, lowercase, de-duplicated, blanks dropped")
    void hashtagNormalization() {
        Video video = new Video(UUID.randomUUID());
        mapper.applyRequest(video, request(), NEW_YORK);
        assertThat(video.getHashtags()).containsExactly("brawlhalla", "gaming");
    }

    @Test
    @DisplayName("engagement metrics are computed on the response")
    void engagementMetrics() {
        Video video = new Video(UUID.randomUUID());
        mapper.applyRequest(video, request(), NEW_YORK);
        var response = mapper.toResponse(video, NEW_YORK);
        assertThat(response.engagementCount()).isEqualTo(950);
        assertThat(response.engagementRate()).isCloseTo(0.095, within(0.0001));
        assertThat(response.viewToFollowerRate()).isCloseTo(0.0025, within(0.0001));
    }
}
