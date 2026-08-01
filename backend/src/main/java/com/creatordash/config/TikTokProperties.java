package com.creatordash.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Credentials for a TikTok developer app (developers.tiktok.com).
 * The integration is disabled when no client key is configured.
 */
@ConfigurationProperties(prefix = "app.tiktok")
public record TikTokProperties(
        String clientKey,
        String clientSecret,
        String redirectUri,
        String frontendRedirect
) {

    public boolean configured() {
        return clientKey != null && !clientKey.isBlank()
                && clientSecret != null && !clientSecret.isBlank();
    }
}
