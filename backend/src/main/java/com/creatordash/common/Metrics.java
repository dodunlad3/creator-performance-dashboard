package com.creatordash.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalTime;

/**
 * Pure calculation helpers shared by services and analytics.
 * All rate calculations are division-by-zero safe and return 0 instead of NaN.
 */
public final class Metrics {

    private Metrics() {
    }

    /**
     * Minutes between start and end. An end time earlier than the start time is
     * treated as crossing midnight (e.g. 23:00 -> 01:30 = 150 minutes).
     *
     * @return duration in minutes, or null when either time is missing
     */
    public static Integer durationMinutes(LocalTime start, LocalTime end) {
        if (start == null || end == null) {
            return null;
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 0) {
            minutes += Duration.ofDays(1).toMinutes();
        }
        return (int) minutes;
    }

    public static long engagementCount(Integer likes, Integer comments, Integer shares, Integer saves) {
        return zero(likes) + zero(comments) + zero(shares) + zero(saves);
    }

    /**
     * Engagements per view, as a fraction (0.05 = 5%). Returns 0 when views are missing or zero.
     */
    public static double engagementRate(long engagementCount, Long views) {
        return safeRate(engagementCount, views);
    }

    /**
     * New followers gained per view, as a fraction. Returns 0 when views are missing or zero.
     */
    public static double viewToFollowerRate(Integer newFollowers, Long views) {
        return safeRate(zero(newFollowers), views);
    }

    public static double safeRate(long numerator, Long denominator) {
        if (denominator == null || denominator == 0) {
            return 0.0;
        }
        return BigDecimal.valueOf(numerator)
                .divide(BigDecimal.valueOf(denominator), 6, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public static long zero(Integer value) {
        return value == null ? 0 : value;
    }

    public static long zero(Long value) {
        return value == null ? 0 : value;
    }
}
