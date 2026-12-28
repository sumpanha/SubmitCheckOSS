package com.submitcheck.assignments;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateAssignmentRequest(
        @NotBlank @Size(min = 2, max = 255) String title,
        @Size(max = 64) String courseCode,
        @Size(max = 5000) String description,
        Instant dueDate
) {}
