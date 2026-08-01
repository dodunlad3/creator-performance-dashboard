package com.creatordash.user.dto;

import com.creatordash.common.Platform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Display name is required")
        @Size(max = 100, message = "Display name must be at most 100 characters")
        String displayName,

        @NotNull(message = "Default platform is required")
        Platform defaultPlatform,

        @NotBlank(message = "Time zone is required")
        @Size(max = 60, message = "Time zone must be at most 60 characters")
        String timeZone
) {
}
