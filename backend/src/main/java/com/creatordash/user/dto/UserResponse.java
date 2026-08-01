package com.creatordash.user.dto;

import com.creatordash.common.Platform;
import com.creatordash.user.User;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String displayName,
        Platform defaultPlatform,
        String timeZone,
        Instant createdAt
) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getDefaultPlatform(),
                user.getTimeZone(),
                user.getCreatedAt());
    }
}
