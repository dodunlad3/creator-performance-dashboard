package com.creatordash.livestream.dto;

import com.creatordash.common.Platform;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public record LivestreamResponse(
        UUID id,
        String title,
        LocalDate streamDate,
        LocalTime startTime,
        LocalTime endTime,
        Integer durationMinutes,
        Platform platform,
        String category,
        Integer averageViewers,
        Integer peakViewers,
        Integer newFollowers,
        Integer likes,
        BigDecimal giftsRevenue,
        String notes,
        List<String> tags,
        boolean demo,
        Instant createdAt
) {
}
