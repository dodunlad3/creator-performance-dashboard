package com.creatordash.analytics;

import com.creatordash.analytics.dto.AnalyticsDtos.CategoryPerformanceResponse;
import com.creatordash.analytics.dto.AnalyticsDtos.FormatSummary;
import com.creatordash.analytics.dto.AnalyticsDtos.GroupPerformance;
import com.creatordash.analytics.dto.AnalyticsDtos.StreamViewersPoint;
import com.creatordash.analytics.dto.AnalyticsDtos.SummaryResponse;
import com.creatordash.analytics.dto.AnalyticsDtos.TimeSeriesPoint;
import com.creatordash.analytics.dto.AnalyticsDtos.VideosVsStreamsResponse;
import com.creatordash.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics", description = "Aggregated performance insights for a date range")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Dashboard KPI summary with previous-period comparison")
    public SummaryResponse summary(@AuthenticationPrincipal UserPrincipal principal,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.summary(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/followers")
    @Operation(summary = "Follower count by date")
    public List<TimeSeriesPoint> followers(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.followerGrowth(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/views")
    @Operation(summary = "Video views by publish date")
    public List<TimeSeriesPoint> views(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.viewsByDate(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/engagement")
    @Operation(summary = "Average engagement rate by publish date")
    public List<TimeSeriesPoint> engagement(@AuthenticationPrincipal UserPrincipal principal,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.engagementRateByDate(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/stream-viewers")
    @Operation(summary = "Average and peak live viewers by stream date")
    public List<StreamViewersPoint> streamViewers(@AuthenticationPrincipal UserPrincipal principal,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.streamViewerTrends(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/categories")
    @Operation(summary = "Performance grouped by content category and game")
    public CategoryPerformanceResponse categories(@AuthenticationPrincipal UserPrincipal principal,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.categoryPerformance(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/day-of-week")
    @Operation(summary = "Video performance by day of the week")
    public List<GroupPerformance> dayOfWeek(@AuthenticationPrincipal UserPrincipal principal,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.performanceByDayOfWeek(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/posting-times")
    @Operation(summary = "Video performance by posting hour")
    public List<GroupPerformance> postingTimes(@AuthenticationPrincipal UserPrincipal principal,
                                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.performanceByPostingHour(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/hashtags")
    @Operation(summary = "Best performing hashtags")
    public List<GroupPerformance> hashtags(@AuthenticationPrincipal UserPrincipal principal,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.hashtagPerformance(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/formats")
    @Operation(summary = "Performance by content format (duration buckets)")
    public List<FormatSummary> formats(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.formatPerformance(principal.getId(), from, normalize(from, to));
    }

    @GetMapping("/videos-vs-streams")
    @Operation(summary = "Videos compared with livestreams")
    public VideosVsStreamsResponse videosVsStreams(@AuthenticationPrincipal UserPrincipal principal,
                                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analyticsService.videosVsStreams(principal.getId(), from, normalize(from, to));
    }

    /** Guards against inverted ranges instead of failing with an obscure result. */
    private LocalDate normalize(LocalDate from, LocalDate to) {
        return to.isBefore(from) ? from : to;
    }
}
