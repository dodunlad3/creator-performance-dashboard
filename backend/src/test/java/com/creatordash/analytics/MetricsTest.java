package com.creatordash.analytics;

import static org.assertj.core.api.Assertions.assertThat;

import com.creatordash.common.Metrics;
import java.time.LocalTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MetricsTest {

    @Test
    @DisplayName("duration is calculated from start and end times")
    void durationSameDay() {
        assertThat(Metrics.durationMinutes(LocalTime.of(19, 0), LocalTime.of(21, 30))).isEqualTo(150);
    }

    @Test
    @DisplayName("a stream crossing midnight is not negative")
    void durationOvernight() {
        assertThat(Metrics.durationMinutes(LocalTime.of(23, 0), LocalTime.of(1, 30))).isEqualTo(150);
    }

    @Test
    @DisplayName("duration is null when either time is missing")
    void durationMissingTimes() {
        assertThat(Metrics.durationMinutes(null, LocalTime.NOON)).isNull();
        assertThat(Metrics.durationMinutes(LocalTime.NOON, null)).isNull();
        assertThat(Metrics.durationMinutes(null, null)).isNull();
    }

    @Test
    @DisplayName("zero-length stream has zero duration")
    void durationZero() {
        assertThat(Metrics.durationMinutes(LocalTime.of(19, 0), LocalTime.of(19, 0))).isZero();
    }

    @Test
    @DisplayName("engagement count sums likes, comments, shares and saves, treating null as zero")
    void engagementCount() {
        assertThat(Metrics.engagementCount(100, 20, 10, 5)).isEqualTo(135);
        assertThat(Metrics.engagementCount(100, null, null, 5)).isEqualTo(105);
        assertThat(Metrics.engagementCount(null, null, null, null)).isZero();
    }

    @Test
    @DisplayName("engagement rate is engagements divided by views")
    void engagementRate() {
        assertThat(Metrics.engagementRate(150, 1000L)).isEqualTo(0.15);
    }

    @Test
    @DisplayName("engagement rate is zero, not an error, when views are zero or missing")
    void engagementRateDivisionByZero() {
        assertThat(Metrics.engagementRate(150, 0L)).isZero();
        assertThat(Metrics.engagementRate(150, null)).isZero();
    }

    @Test
    @DisplayName("view-to-follower conversion handles missing values")
    void viewToFollowerRate() {
        assertThat(Metrics.viewToFollowerRate(50, 10000L)).isEqualTo(0.005);
        assertThat(Metrics.viewToFollowerRate(null, 10000L)).isZero();
        assertThat(Metrics.viewToFollowerRate(50, 0L)).isZero();
    }
}
