package com.submitcheck.assignments;

import java.time.Instant;
import java.util.UUID;

public record AssignmentDto(
        UUID id,
        String title,
        String courseCode,
        String description,
        Instant dueDate,
        AssignmentStatus status,
        boolean requirementsConfirmed,
        Instant createdAt,
        Instant updatedAt
) {
    public static AssignmentDto from(Assignment a) {
        return new AssignmentDto(
                a.getId(),
                a.getTitle(),
                a.getCourseCode(),
                a.getDescription(),
                a.getDueDate(),
                a.getStatus(),
                a.isRequirementsConfirmed(),
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }
}
