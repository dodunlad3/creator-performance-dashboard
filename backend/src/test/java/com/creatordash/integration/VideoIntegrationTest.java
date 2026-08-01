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

class VideoIntegrationTest extends BaseIntegrationTest {

    private static final String VALID_VIDEO = """
            {
              "title": "This combo broke my opponent",
              "platform": "TIKTOK",
              "publishedAt": "2026-07-12T18:30:00",
              "contentCategory": "Gaming",
              "game": "Brawlhalla",
              "views": 10000,
              "likes": 800,
              "comments": 60,
              "shares": 40,
              "saves": 50,
              "newFollowers": 25,
              "durationSeconds": 34,
              "caption": "ranked is pain",
              "hashtags": ["#Brawlhalla", "gaming"],
              "notes": "posted at prime time"
            }
            """;

    @Test
    @DisplayName("create, read, update, delete a video with computed engagement")
    void crudLifecycle() throws Exception {
        JsonNode auth = registerUser();

        MvcResult created = mockMvc.perform(post("/api/v1/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_VIDEO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.engagementCount").value(950))
                .andExpect(jsonPath("$.engagementRate").value(0.095))
                .andExpect(jsonPath("$.hashtags[0]").value("brawlhalla"))
                .andReturn();
        String id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/videos/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedAt").value("2026-07-12T18:30:00"));

        mockMvc.perform(put("/api/v1/videos/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_VIDEO.replace("10000", "20000")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.views").value(20000));

        mockMvc.perform(delete("/api/v1/videos/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/videos/" + id)
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("videos with zero views report a zero engagement rate instead of failing")
    void zeroViewsSafeRate() throws Exception {
        JsonNode auth = registerUser();
        mockMvc.perform(post("/api/v1/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_VIDEO.replace("\"views\": 10000", "\"views\": 0")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.engagementRate").value(0.0))
                .andExpect(jsonPath("$.viewToFollowerRate").value(0.0));
    }

    @Test
    @DisplayName("videos can be filtered by game and sorted by views")
    void searchSortFilter() throws Exception {
        JsonNode auth = registerUser();
        mockMvc.perform(post("/api/v1/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_VIDEO))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_VIDEO
                                .replace("This combo broke my opponent", "Tech setup tour")
                                .replace("\"game\": \"Brawlhalla\"", "\"game\": null")
                                .replace("10000", "50000")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/videos?game=brawlhalla")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/v1/videos?sort=views&direction=desc")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Tech setup tour"));
    }

    @Test
    @DisplayName("invalid video input is rejected with field errors")
    void validation() throws Exception {
        JsonNode auth = registerUser();
        mockMvc.perform(post("/api/v1/videos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(auth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"views\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.platform").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.publishedAt").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.views").isNotEmpty());
    }
}
