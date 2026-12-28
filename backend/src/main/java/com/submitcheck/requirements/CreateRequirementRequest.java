package com.submitcheck.requirements;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRequirementRequest(
        @NotNull RequirementCategory category,
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 4000) String description,
        @Size(max = 255) String expectedValue,
        Boolean mandatory
) {}
