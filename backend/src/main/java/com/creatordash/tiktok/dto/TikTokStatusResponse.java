package com.creatordash.tiktok.dto;

import java.time.Instant;

public record TikTokStatusResponse(
        boolean configured,
        boolean connected,
        String tiktokDisplayName,
        Instant lastSyncAt
) {
}
