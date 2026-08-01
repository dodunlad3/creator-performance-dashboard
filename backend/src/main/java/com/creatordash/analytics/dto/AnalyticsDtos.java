package com.creatordash.analytics.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Response shapes for the analytics API. Grouped in one file because they are
 * small immutable records that only exist to serialize analytics results.
 */
public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    /** Core totals for one period; used for both the current and previous period. */
    public record PeriodStats(
            long totalVideoViews,
            int totalVideosPosted,
            int totalLivestreams,
            long totalStreamingMinutes,
            double averageLiveViewers,
            int peakLiveViewers,
            double averageEngagementRate,
            int followerChange
    ) {
    }

    public record BestVideo(UUID id, String title, long views, double engagementRate) {
    }

    public record BestLivestream(UUID id, String title, int peakViewers, LocalDate streamDate) {
    }

    public record ActivityItem(String type, UUID id, String title, LocalDate date) {
    }

    public record SummaryResponse(
            Integer totalFollowers,
            PeriodStats current,
            PeriodStats previous,
            BestVideo bestVideo,
            BestLivestream bestLivestream,
            List<ActivityItem> recentActivity
    ) {
    }

    public record TimeSeriesPoint(LocalDate date, double value) {
    }

    public record StreamViewersPoint(LocalDate date, double averageViewers, int peakViewers) {
    }

    /**
     * Aggregated performance for one group (category, game, hashtag, day of week...).
     * lowSample flags groups with too few entries to draw meaningful conclusions.
     */
    public record GroupPerformance(
            String name,
            int count,
            long totalViews,
            double averageViews,
            double averageEngagementRate,
            boolean lowSample
    ) {
    }

    public record StreamGroupPerformance(
            String name,
            int count,
            double averageViewers,
            int peakViewers,
            long totalMinutes,
            boolean lowSample
    ) {
    }

    public record CategoryPerformanceResponse(
            List<GroupPerformance> videosByCategory,
            List<GroupPerformance> videosByGame,
            List<StreamGroupPerformance> streamsByCategory
    ) {
    }

    public record FormatSummary(
            String format,
            int count,
            double averageViews,
            double averageEngagementRate,
            boolean lowSample
    ) {
    }

    public record VideosVsStreamsResponse(
            int videoCount,
            long videoViews,
            double videoAverageEngagementRate,
            long videoNewFollowers,
            int streamCount,
            long streamMinutes,
            double streamAverageViewers,
            long streamNewFollowers,
            boolean lowSample
    ) {
    }
}
