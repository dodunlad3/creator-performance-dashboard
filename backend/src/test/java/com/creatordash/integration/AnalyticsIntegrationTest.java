package com.creatordash.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class AnalyticsIntegrationTest extends BaseIntegrationTest {

    private String range() {
        LocalDate today = LocalDate.now();
        return "from=" + today.minusDays(90) + "&to=" + today;
    }

    @Test
    @DisplayName("demo data feeds the summary, hashtag and comparison analytics")
    void demoDataDrivesAnalytics() throws Exception {
        JsonNode auth = registerUser();

        mockMvc.perform(post("/api/v1/data/demo")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/analytics/summary?" + range())
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFollowers").value(Matchers.greaterThan(1000)))
                .andExpect(jsonPath("$.current.totalVideosPosted").value(18))
                .andExpect(jsonPath("$.current.totalLivestreams").value(10))
                .andExpect(jsonPath("$.current.totalStreamingMinutes").value(Matchers.greaterThan(1000)))
                .andExpect(jsonPath("$.bestVideo.title").isNotEmpty())
                .andExpect(jsonPath("$.bestLivestream.title").isNotEmpty())
                .andExpect(jsonPath("$.recentActivity").isNotEmpty());

        mockMvc.perform(get("/api/v1/analytics/hashtags?" + range())
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value(Matchers.startsWith("#")))
                .andExpect(jsonPath("$[0].count").value(Matchers.greaterThan(0)));

        mockMvc.perform(get("/api/v1/analytics/videos-vs-streams?" + range())
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videoCount").value(18))
                .andExpect(jsonPath("$.streamCount").value(10))
                .andExpect(jsonPath("$.lowSample").value(false));

        mockMvc.perform(get("/api/v1/analytics/categories?" + range())
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.videosByCategory").isNotEmpty())
                .andExpect(jsonPath("$.streamsByCategory").isNotEmpty());
    }

    @Test
    @DisplayName("clearing demo data removes it without touching analytics availability")
    void clearDemoData() throws Exception {
        JsonNode auth = registerUser();
        mockMvc.perform(post("/api/v1/data/demo")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/data/demo")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/analytics/summary?" + range())
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.current.totalVideosPosted").value(0))
                .andExpect(jsonPath("$.current.totalLivestreams").value(0));
    }

    @Test
    @DisplayName("CSV export returns a well-formed attachment")
    void csvExport() throws Exception {
        JsonNode auth = registerUser();
        mockMvc.perform(post("/api/v1/data/demo")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/data/export/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .header().string("Content-Disposition", Matchers.containsString("videos.csv")))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .content().string(Matchers.startsWith("title,platform,published_at")));
    }
}
