package com.creatordash.tiktok.dto;

public record SyncResultResponse(
        int videosCreated,
        int videosUpdated,
        Integer followerCount
) {
}
