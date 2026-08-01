package com.creatordash.auth.dto;

import com.creatordash.user.dto.UserResponse;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserResponse user
) {
}
