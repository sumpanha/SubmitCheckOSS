package com.submitcheck.tasks;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TaskDtos {
    private TaskDtos() {}

    public record CreateTaskRequest(
            @NotBlank @Size(min = 2, max = 255) String title,
            @Size(max = 5000) String description,
            TaskPriority priority,
            @DecimalMin("0.5") @DecimalMax("80.0") Double estimatedHours,
            UUID assigneeMemberId,
            Instant dueDate
    ) {}

    public record UpdateTaskRequest(
            @Size(min = 2, max = 255) String title,
            @Size(max = 5000) String description,
            TaskStatus status,
            TaskPriority priority,
            @DecimalMin("0.5") @DecimalMax("80.0") Double estimatedHours,
            UUID assigneeMemberId,
            Boolean clearAssignee,
            Instant dueDate,
            Boolean approved
    ) {}

    public record AddCommentRequest(
            @NotBlank @Size(max = 2000) String body
    ) {}

    public record TaskDto(
            UUID id,
            UUID groupId,
            String groupName,
            String title,
            String description,
            TaskStatus status,
            TaskPriority priority,
            double estimatedHours,
            UUID assigneeMemberId,
            String assigneeName,
            Instant dueDate,
            UUID sourceRequirementId,
            boolean approved,
            int displayOrder,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record TaskCommentDto(
            UUID id,
            UUID taskId,
            UUID authorId,
            String authorName,
            String body,
            Instant createdAt
    ) {
        public static TaskCommentDto from(TaskComment c) {
            return new TaskCommentDto(c.getId(), c.getTaskId(), c.getAuthorId(), c.getAuthorName(), c.getBody(), c.getCreatedAt());
        }
    }

    public record ActivityLogDto(
            UUID id,
            UUID groupId,
            UUID taskId,
            String actorName,
            String actionSummary,
            Instant createdAt
    ) {
        public static ActivityLogDto from(TaskActivityLog l) {
            return new ActivityLogDto(l.getId(), l.getGroupId(), l.getTaskId(), l.getActorName(), l.getActionSummary(), l.getCreatedAt());
        }
    }
}
