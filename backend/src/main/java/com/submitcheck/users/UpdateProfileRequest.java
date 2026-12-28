package com.submitcheck.users;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(min = 2, max = 150) String fullName,
        @Size(max = 200) String institution,
        Boolean aiConsentEnabled,
        Boolean aiDetectionEnabled
) {}
