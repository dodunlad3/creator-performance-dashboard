package com.creatordash.video.dto;

import com.creatordash.common.Platform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

/**
 * publishedAt is interpreted in the user's configured time zone and stored as UTC.
 */
public record VideoRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotNull(message = "Platform is required")
        Platform platform,

        @NotNull(message = "Published date is required")
        LocalDateTime publishedAt,

        @Size(max = 60, message = "Category must be at most 60 characters")
        String contentCategory,

        @Size(max = 100, message = "Game must be at most 100 characters")
        String game,

        @PositiveOrZero(message = "Views must be zero or positive")
        Long views,

        @PositiveOrZero(message = "Likes must be zero or positive")
        Integer likes,

        @PositiveOrZero(message = "Comments must be zero or positive")
        Integer comments,

        @PositiveOrZero(message = "Shares must be zero or positive")
        Integer shares,

        @PositiveOrZero(message = "Saves must be zero or positive")
        Integer saves,

        @PositiveOrZero(message = "New followers must be zero or positive")
        Integer newFollowers,

        @PositiveOrZero(message = "Duration must be zero or positive")
        Integer durationSeconds,

        @Size(max = 500, message = "Video URL must be at most 500 characters")
        String videoUrl,

        @Size(max = 5000, message = "Caption must be at most 5000 characters")
        String caption,

        @Size(max = 30, message = "At most 30 hashtags are allowed")
        List<@Size(max = 80, message = "Hashtags must be at most 80 characters") String> hashtags,

        @Size(max = 5000, message = "Notes must be at most 5000 characters")
        String notes
) {
}
