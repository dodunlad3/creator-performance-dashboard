package com.creatordash.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.creatordash.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/** Covers bugs found by running the app end to end rather than by the original tests. */
class RegressionIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private JwtService jwtService;

    private void seedDemo(JsonNode auth) throws Exception {
        mockMvc.perform(post("/api/v1/data/demo").header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());
    }

    private void recordFollowers(JsonNode auth, LocalDate date, int count) throws Exception {
        mockMvc.perform(post("/api/v1/followers").header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"snapshotDate\":\"%s\",\"followerCount\":%d}".formatted(date, count)))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    @DisplayName("demo data can be loaded twice")
    void demoDataReloads() throws Exception {
        JsonNode auth = registerUser();
        seedDemo(auth);
        seedDemo(auth);
    }

    @Test
    @DisplayName("real follower counts survive loading and clearing demo data")
    void demoDataKeepsRealSnapshots() throws Exception {
        JsonNode auth = registerUser();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        recordFollowers(auth, today, 5000);
        seedDemo(auth);
        // Overwrites a demo row, which must then count as real.
        recordFollowers(auth, today.minusDays(2), 4900);

        mockMvc.perform(delete("/api/v1/data/demo").header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/followers").header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(jsonPath("$[*].followerCount", Matchers.contains(4900, 5000)));
    }

    @Test
    @DisplayName("the first recorded follower count is a baseline, not growth")
    void firstSnapshotIsNotGrowth() throws Exception {
        JsonNode auth = registerUser();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String url = "/api/v1/analytics/summary?from=" + today.minusDays(29) + "&to=" + today;

        recordFollowers(auth, today.minusDays(3), 5000);
        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(jsonPath("$.current.followerChange").value(0));

        recordFollowers(auth, today, 5040);
        mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(jsonPath("$.current.followerChange").value(40));
    }

    @Test
    @DisplayName("an OAuth state token cannot be used to sign in")
    void stateTokenIsNotAnAccessToken() throws Exception {
        UUID userId = UUID.fromString(registerUser().get("user").get("id").asText());
        String state = jwtService.generateStateToken(userId);

        mockMvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + state))
                .andExpect(status().isUnauthorized());
        assertThat(jwtService.parseStateToken(state)).isNotNull();
    }

    @Test
    @DisplayName("concurrent refreshes with one token succeed exactly once")
    void refreshTokenIsSingleUse() throws Exception {
        String body = "{\"refreshToken\":\"%s\"}".formatted(registerUser().get("refreshToken").asText());
        Callable<Integer> refresh = () -> mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getStatus();

        List<Integer> statuses = new java.util.ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            for (Future<Integer> result : pool.invokeAll(List.of(refresh, refresh, refresh, refresh))) {
                statuses.add(result.get());
            }
        }
        assertThat(statuses).containsExactlyInAnyOrder(200, 401, 401, 401);
    }

    @Test
    @DisplayName("registration stores the browser's time zone and tolerates unknown ones")
    void registrationTimeZone() throws Exception {
        for (String[] pair : new String[][] {{"America/New_York", "America/New_York"}, {"Mars/Base", "UTC"}}) {
            mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                            {"email":"%s@example.com","password":"secure-password-1","displayName":"T","timeZone":"%s"}
                            """.formatted(UUID.randomUUID(), pair[0])))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.user.timeZone").value(pair[1]));
        }
    }

    @Test
    @DisplayName("cancelling or failing TikTok authorization returns to the app")
    void tikTokCallbackFailuresRedirect() throws Exception {
        mockMvc.perform(get("/api/v1/tiktok/callback?error=access_denied&state=x"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", Matchers.endsWith("/settings?tiktok=denied")));
        mockMvc.perform(get("/api/v1/tiktok/callback?code=x&state=forged"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", Matchers.endsWith("/settings?tiktok=error")));
    }

    @Test
    @DisplayName("client mistakes are reported as 4xx, not 500")
    void clientErrors() throws Exception {
        String bearer = bearer(registerUser());
        mockMvc.perform(get("/api/v1/analytics/summary").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required parameter: from"));
        mockMvc.perform(patch("/api/v1/auth/login")).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
        mockMvc.perform(put("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"T\",\"defaultPlatform\":\"TIKTOK\",\"timeZone\":\"Mars/Base\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("day-of-week performance is in calendar order")
    void dayOfWeekOrder() throws Exception {
        JsonNode auth = registerUser();
        // 2026-07-06 is a Monday; later days get more views, so view order is the reverse.
        for (int day = 0; day < 3; day++) {
            mockMvc.perform(post("/api/v1/videos").header(HttpHeaders.AUTHORIZATION, bearer(auth))
                            .contentType(MediaType.APPLICATION_JSON).content("""
                            {"title":"v","platform":"TIKTOK","publishedAt":"2026-07-0%dT12:00:00","views":%d}
                            """.formatted(6 + day, 100 * (day + 1))))
                    .andExpect(status().isCreated());
        }
        mockMvc.perform(get("/api/v1/analytics/day-of-week?from=2026-07-01&to=2026-07-31")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(jsonPath("$[*].name", Matchers.contains("MONDAY", "TUESDAY", "WEDNESDAY")));
    }
}
