package com.creatordash.tiktok;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.creatordash.config.TikTokProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TikTokApiClientTest {

    private MockRestServiceServer server;
    private TikTokApiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TikTokApiClient(
                new TikTokProperties("key", "secret", "https://example.com/callback", "https://example.com/settings"),
                new ObjectMapper(), builder);
    }

    @Test
    @DisplayName("a video page is mapped from TikTok's response envelope")
    void mapsVideoPage() {
        server.expect(requestTo(Matchers.containsString("/v2/video/list/"))).andRespond(withSuccess("""
                {"data":{"videos":[{"id":"7","video_description":"hi #fyp","view_count":10,"unknown":1}],
                 "cursor":42,"has_more":true},"error":{"code":"ok","message":""}}
                """, MediaType.APPLICATION_JSON));

        TikTokApi.VideoPage page = client.fetchVideos("token", null);

        assertThat(page.videos()).singleElement()
                .satisfies(video -> assertThat(video.viewCount()).isEqualTo(10));
        assertThat(page.cursor()).isEqualTo(42);
        assertThat(page.hasMore()).isTrue();
    }

    @Test
    @DisplayName("TikTok's own explanation of an HTTP error reaches the user")
    void surfacesApiErrors() {
        server.expect(requestTo(Matchers.containsString("/v2/video/list/")))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"data":{},"error":{"code":"scope_not_authorized","message":"Scope missing"}}
                        """));

        assertThatThrownBy(() -> client.fetchVideos("token", null))
                .isInstanceOf(TikTokApiException.class)
                .hasMessage("TikTok API error: scope_not_authorized - Scope missing");
    }

    @Test
    @DisplayName("token endpoint errors include TikTok's description")
    void surfacesTokenErrors() {
        server.expect(requestTo(Matchers.containsString("/v2/oauth/token/")))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("""
                        {"error":"invalid_grant","error_description":"Code expired"}
                        """));

        assertThatThrownBy(() -> client.exchangeCode("code"))
                .isInstanceOf(TikTokApiException.class)
                .hasMessageContaining("invalid_grant - Code expired");
    }
}
