package com.submitcheck.groups;

import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class GroupDtos {
    private GroupDtos() {}

    public record CreateGroupRequest(
            @NotBlank @Size(min = 2, max = 255) String name,
            @Size(max = 64) String courseCode,
            @Size(max = 5000) String description,
            UUID assignmentId,
            Instant dueDate
    ) {}

    public record UpdateGroupRequest(
            @Size(min = 2, max = 255) String name,
            @Size(max = 64) String courseCode,
            @Size(max = 5000) String description,
            UUID assignmentId,
            Instant dueDate
    ) {}

    public record AddMemberRequest(
            @NotBlank @Size(min = 2, max = 150) String memberName,
            @NotBlank @Email @Size(max = 255) String memberEmail,
            GroupRole role,
            @Size(max = 120) String preferredFocus,
            @Min(1) @Max(60) Integer availabilityHours
    ) {}

    public record UpdateMemberRequest(
            @Size(min = 2, max = 150) String memberName,
            GroupRole role,
            @Size(max = 120) String preferredFocus,
            @Min(1) @Max(60) Integer availabilityHours
    ) {}

    public record GroupMemberDto(
            UUID id,
            UUID groupId,
            UUID userId,
            String memberName,
            String memberEmail,
            GroupRole role,
            String preferredFocus,
            int availabilityHours,
            Instant joinedAt
    ) {
        public static GroupMemberDto from(GroupMember m) {
            return new GroupMemberDto(
                    m.getId(),
                    m.getGroupId(),
                    m.getUserId(),
                    m.getMemberName(),
                    m.getMemberEmail(),
                    m.getRole(),
                    m.getPreferredFocus(),
                    m.getAvailabilityHours(),
                    m.getJoinedAt()
            );
        }
    }

    public record ProjectGroupDto(
            UUID id,
            String name,
            String courseCode,
            String description,
            UUID assignmentId,
            Instant dueDate,
            UUID createdBy,
            List<GroupMemberDto> members,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static ProjectGroupDto from(ProjectGroup g, List<GroupMember> members) {
            return new ProjectGroupDto(
                    g.getId(),
                    g.getName(),
                    g.getCourseCode(),
                    g.getDescription(),
                    g.getAssignmentId(),
                    g.getDueDate(),
                    g.getCreatedBy(),
                    members.stream().map(GroupMemberDto::from).toList(),
                    g.getCreatedAt(),
                    g.getUpdatedAt()
            );
        }
    }
}
