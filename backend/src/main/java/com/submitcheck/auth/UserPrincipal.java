package com.submitcheck.auth;

import com.submitcheck.users.UserRole;

import java.util.UUID;

public record UserPrincipal(
        UUID id,
        String email,
        UserRole role
) {}
