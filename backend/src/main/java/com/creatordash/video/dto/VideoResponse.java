package com.creatordash.video.dto;

import com.creatordash.common.Platform;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record VideoResponse(
        UUID id,
        String title,
        Platform platform,
        LocalDateTime publishedAt,
        String contentCategory,
        String game,
        Long views,
        Integer likes,
        Integer comments,
        Integer shares,
        Integer saves,
        Integer newFollowers,
        Integer durationSeconds,
        String videoUrl,
        String caption,
        List<String> hashtags,
        String notes,
        long engagementCount,
        double engagementRate,
        double viewToFollowerRate,
        boolean demo,
        Instant createdAt
) {
}
