package com.creatordash.tiktok;

import com.creatordash.config.TikTokProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * RestClient-based implementation of TikTok's OAuth and Display API.
 * Endpoints: https://developers.tiktok.com/doc/display-api-get-started
 */
@Component
public class TikTokApiClient implements TikTokApi {

    private static final String BASE_URL = "https://open.tiktokapis.com";
    private static final String VIDEO_FIELDS =
            "id,title,video_description,duration,create_time,share_url,"
                    + "view_count,like_count,comment_count,share_count";
    private static final String USER_FIELDS = "open_id,display_name,follower_count";

    private final RestClient restClient;
    private final TikTokProperties properties;
    private final ObjectMapper objectMapper;

    @Autowired
    public TikTokApiClient(TikTokProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, RestClient.builder());
    }

    TikTokApiClient(TikTokProperties properties, ObjectMapper objectMapper, RestClient.Builder builder) {
        this.restClient = builder.baseUrl(BASE_URL).build();
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public TokenResponse exchangeCode(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_key", properties.clientKey());
        form.add("client_secret", properties.clientSecret());
        form.add("code", code);
        form.add("grant_type", "authorization_code");
        form.add("redirect_uri", properties.redirectUri());
        return requestToken(form);
    }

    @Override
    public TokenResponse refreshAccessToken(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_key", properties.clientKey());
        form.add("client_secret", properties.clientSecret());
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        return requestToken(form);
    }

    private TokenResponse requestToken(MultiValueMap<String, String> form) {
        try {
            TokenResponse response = restClient.post()
                    .uri("/v2/oauth/token/")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
            if (response == null || response.accessToken() == null) {
                String detail = response == null ? "empty response"
                        : response.error() + ": " + response.errorDescription();
                throw new TikTokApiException("TikTok token request failed (" + detail + ")");
            }
            return response;
        } catch (RestClientResponseException ex) {
            throw new TikTokApiException("TikTok token request failed (" + describeError(ex) + ")", ex);
        } catch (RestClientException ex) {
            throw new TikTokApiException("TikTok token endpoint unreachable", ex);
        }
    }

    @Override
    public UserInfo fetchUserInfo(String accessToken) {
        JsonNode data = getData(() -> restClient.get()
                .uri("/v2/user/info/?fields={fields}", USER_FIELDS)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .body(String.class));
        JsonNode user = data.path("user");
        if (user.isMissingNode()) {
            throw new TikTokApiException("TikTok user info response is missing user data");
        }
        return new UserInfo(
                user.path("open_id").asText(null),
                user.path("display_name").asText(null),
                user.hasNonNull("follower_count") ? user.get("follower_count").asInt() : null);
    }

    @Override
    public VideoPage fetchVideos(String accessToken, Long cursor) {
        Map<String, Object> body = cursor == null
                ? Map.of("max_count", 20)
                : Map.of("max_count", 20, "cursor", cursor);
        JsonNode data = getData(() -> restClient.post()
                .uri("/v2/video/list/?fields={fields}", VIDEO_FIELDS)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class));
        List<TikTokVideo> videos = new ArrayList<>();
        for (JsonNode node : data.path("videos")) {
            try {
                videos.add(objectMapper.treeToValue(node, TikTokVideo.class));
            } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                throw new TikTokApiException("Unexpected video payload from TikTok", ex);
            }
        }
        return new VideoPage(
                videos,
                data.hasNonNull("cursor") ? data.get("cursor").asLong() : null,
                data.path("has_more").asBoolean(false));
    }

    @Override
    public void revoke(String accessToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_key", properties.clientKey());
        form.add("client_secret", properties.clientSecret());
        form.add("token", accessToken);
        try {
            restClient.post()
                    .uri("/v2/oauth/revoke/")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            // Best effort: the local connection is removed regardless.
        }
    }

    /**
     * TikTok explains 4xx/5xx responses in the body: {error: {code, message}} on the
     * Display API, {error, error_description} on the OAuth endpoints.
     */
    private String describeError(RestClientResponseException ex) {
        String status = "HTTP " + ex.getStatusCode().value();
        try {
            JsonNode root = objectMapper.readTree(ex.getResponseBodyAsString());
            JsonNode error = root.path("error");
            String code = error.isObject() ? error.path("code").asText("") : error.asText("");
            String message = error.isObject()
                    ? error.path("message").asText("")
                    : root.path("error_description").asText("");
            return code.isEmpty() ? status : code + " - " + message;
        } catch (com.fasterxml.jackson.core.JsonProcessingException parseFailure) {
            return status;
        }
    }

    /** Executes a Display API call and unwraps the {data, error} envelope. */
    private JsonNode getData(java.util.function.Supplier<String> call) {
        String raw;
        try {
            raw = call.get();
        } catch (RestClientResponseException ex) {
            throw new TikTokApiException("TikTok API error: " + describeError(ex), ex);
        } catch (RestClientException ex) {
            throw new TikTokApiException("TikTok API unreachable", ex);
        }
        try {
            JsonNode root = objectMapper.readTree(raw == null ? "{}" : raw);
            String code = root.path("error").path("code").asText("");
            if (!code.isEmpty() && !"ok".equals(code)) {
                throw new TikTokApiException("TikTok API error: " + code + " - "
                        + root.path("error").path("message").asText(""));
            }
            return root.path("data");
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            throw new TikTokApiException("Unexpected response from TikTok API", ex);
        }
    }
}
