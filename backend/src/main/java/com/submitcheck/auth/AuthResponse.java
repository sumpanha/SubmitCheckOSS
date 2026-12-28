package com.submitcheck.auth;

import com.submitcheck.users.UserDto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserDto user
) {}
