package com.creatordash.tiktok;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Thin abstraction over TikTok's OAuth and Display API endpoints so the sync
 * logic can be unit tested without network access.
 */
public interface TikTokApi {

    TokenResponse exchangeCode(String code);

    TokenResponse refreshAccessToken(String refreshToken);

    UserInfo fetchUserInfo(String accessToken);

    VideoPage fetchVideos(String accessToken, Long cursor);

    void revoke(String accessToken);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("refresh_token") String refreshToken,
            @JsonProperty("expires_in") Long expiresIn,
            @JsonProperty("open_id") String openId,
            @JsonProperty("scope") String scope,
            @JsonProperty("error") String error,
            @JsonProperty("error_description") String errorDescription
    ) {
    }

    record UserInfo(String openId, String displayName, Integer followerCount) {
    }

    record VideoPage(List<TikTokVideo> videos, Long cursor, boolean hasMore) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record TikTokVideo(
            @JsonProperty("id") String id,
            @JsonProperty("title") String title,
            @JsonProperty("video_description") String videoDescription,
            @JsonProperty("duration") Integer duration,
            @JsonProperty("create_time") Long createTime,
            @JsonProperty("share_url") String shareUrl,
            @JsonProperty("view_count") Long viewCount,
            @JsonProperty("like_count") Integer likeCount,
            @JsonProperty("comment_count") Integer commentCount,
            @JsonProperty("share_count") Integer shareCount
    ) {
    }
}
