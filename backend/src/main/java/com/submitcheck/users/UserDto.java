package com.submitcheck.users;

import java.time.Instant;
import java.util.UUID;

public record UserDto(
        UUID id,
        String email,
        String fullName,
        UserRole role,
        String institution,
        boolean aiConsentEnabled,
        boolean aiDetectionEnabled,
        Instant createdAt
) {
    public static UserDto from(User user) {
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getInstitution(),
                user.isAiConsentEnabled(),
                user.isAiDetectionEnabled(),
                user.getCreatedAt()
        );
    }
}
