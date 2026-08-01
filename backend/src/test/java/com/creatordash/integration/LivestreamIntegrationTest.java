package com.creatordash.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class LivestreamIntegrationTest extends BaseIntegrationTest {

    private static final String VALID_STREAM = """
            {
              "title": "Brawlhalla ranked grind",
              "streamDate": "2026-07-10",
              "startTime": "19:00",
              "endTime": "21:30",
              "platform": "TIKTOK",
              "category": "Brawlhalla",
              "averageViewers": 45,
              "peakViewers": 120,
              "newFollowers": 18,
              "likes": 900,
              "giftsRevenue": 12.50,
              "notes": "Good chat energy",
              "tags": ["brawlhalla", "ranked"]
            }
            """;

    @Test
    @DisplayName("create, read, update, delete a livestream")
    void crudLifecycle() throws Exception {
        JsonNode auth = registerUser();

        MvcResult created = mockMvc.perform(post("/api/v1/livestreams")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_STREAM))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Brawlhalla ranked grind"))
                .andExpect(jsonPath("$.durationMinutes").value(150))
                .andExpect(jsonPath("$.giftsRevenue").value(12.50))
                .andReturn();
        String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/livestreams/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[0]").value("brawlhalla"));

        mockMvc.perform(put("/api/v1/livestreams/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_STREAM.replace("Brawlhalla ranked grind", "Updated title")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"));

        mockMvc.perform(delete("/api/v1/livestreams/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/livestreams/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("livestreams are searchable and paginated")
    void searchAndFilter() throws Exception {
        JsonNode auth = registerUser();
        mockMvc.perform(post("/api/v1/livestreams")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_STREAM))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/livestreams?q=ranked&platform=TIKTOK&page=0&size=10")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].category").value("Brawlhalla"));

        mockMvc.perform(get("/api/v1/livestreams?q=no-such-stream")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("one user's livestreams are invisible to another user")
    void ownershipIsolation() throws Exception {
        JsonNode owner = registerUser();
        JsonNode intruder = registerUser();

        MvcResult created = mockMvc.perform(post("/api/v1/livestreams")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_STREAM))
                .andExpect(status().isCreated())
                .andReturn();
        String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/livestreams/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(intruder)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("invalid livestream input is rejected with field errors")
    void validation() throws Exception {
        JsonNode auth = registerUser();
        mockMvc.perform(post("/api/v1/livestreams")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"platform\":\"TIKTOK\",\"averageViewers\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.streamDate").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.averageViewers").isNotEmpty());
    }
}
