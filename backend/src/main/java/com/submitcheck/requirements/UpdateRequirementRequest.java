package com.submitcheck.requirements;

import jakarta.validation.constraints.Size;

public record UpdateRequirementRequest(
        RequirementCategory category,
        @Size(min = 1, max = 255) String title,
        @Size(min = 1, max = 4000) String description,
        @Size(max = 255) String expectedValue,
        Boolean mandatory,
        Boolean userVerified
) {}
