package com.submitcheck.tasks;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "group_tasks")
public class GroupTask {

    @Id
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TaskStatus status = TaskStatus.TODO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TaskPriority priority = TaskPriority.MEDIUM;

    @Column(name = "estimated_hours", nullable = false)
    private double estimatedHours = 2.0;

    @Column(name = "assignee_member_id")
    private UUID assigneeMemberId;

    @Column(name = "due_date")
    private Instant dueDate;

    @Column(name = "source_requirement_id")
    private UUID sourceRequirementId;

    @Column(nullable = false)
    private boolean approved = true;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GroupTask() {}

    public GroupTask(
            UUID id,
            UUID groupId,
            String title,
            String description,
            TaskPriority priority,
            double estimatedHours,
            UUID assigneeMemberId,
            Instant dueDate,
            UUID sourceRequirementId,
            boolean approved,
            int displayOrder,
            UUID createdBy
    ) {
        this.id = id;
        this.groupId = groupId;
        this.title = title;
        this.description = description;
        this.priority = priority != null ? priority : TaskPriority.MEDIUM;
        this.estimatedHours = estimatedHours > 0 ? estimatedHours : 2.0;
        this.assigneeMemberId = assigneeMemberId;
        this.dueDate = dueDate;
        this.sourceRequirementId = sourceRequirementId;
        this.approved = approved;
        this.displayOrder = displayOrder;
        this.createdBy = createdBy;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getGroupId() { return groupId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TaskStatus getStatus() { return status; }
    public TaskPriority getPriority() { return priority; }
    public double getEstimatedHours() { return estimatedHours; }
    public UUID getAssigneeMemberId() { return assigneeMemberId; }
    public Instant getDueDate() { return dueDate; }
    public UUID getSourceRequirementId() { return sourceRequirementId; }
    public boolean isApproved() { return approved; }
    public int getDisplayOrder() { return displayOrder; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public void setPriority(TaskPriority priority) { this.priority = priority; }
    public void setEstimatedHours(double estimatedHours) { this.estimatedHours = estimatedHours; }
    public void setAssigneeMemberId(UUID assigneeMemberId) { this.assigneeMemberId = assigneeMemberId; }
    public void setDueDate(Instant dueDate) { this.dueDate = dueDate; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
