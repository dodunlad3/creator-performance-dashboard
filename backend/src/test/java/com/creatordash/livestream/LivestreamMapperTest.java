package com.creatordash.livestream;

import static org.assertj.core.api.Assertions.assertThat;

import com.creatordash.common.Platform;
import com.creatordash.livestream.dto.LivestreamRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LivestreamMapperTest {

    private final LivestreamMapper mapper = new LivestreamMapper();

    private LivestreamRequest request(LocalTime start, LocalTime end, Integer manualDuration) {
        return new LivestreamRequest("Ranked grind", LocalDate.of(2026, 7, 1), start, end,
                manualDuration, Platform.TIKTOK, "Brawlhalla", 40, 90, 12, 500,
                new BigDecimal("12.50"), "notes", List.of(" Brawlhalla ", "ranked", "", "ranked"));
    }

    @Test
    @DisplayName("duration is auto-calculated when start and end times are present")
    void durationAutoCalculated() {
        Livestream livestream = new Livestream(UUID.randomUUID());
        mapper.applyRequest(livestream, request(LocalTime.of(20, 0), LocalTime.of(22, 45), 999));
        assertThat(livestream.getDurationMinutes()).isEqualTo(165);
    }

    @Test
    @DisplayName("manual duration is kept when times are missing")
    void manualDurationFallback() {
        Livestream livestream = new Livestream(UUID.randomUUID());
        mapper.applyRequest(livestream, request(null, null, 120));
        assertThat(livestream.getDurationMinutes()).isEqualTo(120);
    }

    @Test
    @DisplayName("tags are trimmed, lowercased and de-duplicated")
    void tagNormalization() {
        Livestream livestream = new Livestream(UUID.randomUUID());
        mapper.applyRequest(livestream, request(null, null, null));
        assertThat(livestream.getTags()).containsExactly("brawlhalla", "ranked");
    }

    @Test
    @DisplayName("response mirrors entity fields")
    void toResponse() {
        Livestream livestream = new Livestream(UUID.randomUUID());
        mapper.applyRequest(livestream, request(LocalTime.of(19, 0), LocalTime.of(21, 0), null));
        var response = mapper.toResponse(livestream);
        assertThat(response.title()).isEqualTo("Ranked grind");
        assertThat(response.durationMinutes()).isEqualTo(120);
        assertThat(response.platform()).isEqualTo(Platform.TIKTOK);
        assertThat(response.giftsRevenue()).isEqualByComparingTo("12.50");
    }
}
