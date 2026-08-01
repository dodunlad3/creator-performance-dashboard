package com.creatordash.livestream.dto;

import com.creatordash.common.Platform;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record LivestreamRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotNull(message = "Stream date is required")
        LocalDate streamDate,

        LocalTime startTime,

        LocalTime endTime,

        @PositiveOrZero(message = "Duration must be zero or positive")
        Integer durationMinutes,

        @NotNull(message = "Platform is required")
        Platform platform,

        @Size(max = 100, message = "Category must be at most 100 characters")
        String category,

        @PositiveOrZero(message = "Average viewers must be zero or positive")
        Integer averageViewers,

        @PositiveOrZero(message = "Peak viewers must be zero or positive")
        Integer peakViewers,

        @PositiveOrZero(message = "New followers must be zero or positive")
        Integer newFollowers,

        @PositiveOrZero(message = "Likes must be zero or positive")
        Integer likes,

        @DecimalMin(value = "0.00", message = "Gifts/revenue must be zero or positive")
        BigDecimal giftsRevenue,

        @Size(max = 5000, message = "Notes must be at most 5000 characters")
        String notes,

        @Size(max = 20, message = "At most 20 tags are allowed")
        List<@Size(max = 60, message = "Tags must be at most 60 characters") String> tags
) {
}
