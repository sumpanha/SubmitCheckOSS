package com.submitcheck.groups;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "project_groups")
public class ProjectGroup {

    @Id
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "course_code", length = 64)
    private String courseCode;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "assignment_id")
    private UUID assignmentId;

    @Column(name = "due_date")
    private Instant dueDate;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProjectGroup() {}

    public ProjectGroup(
            UUID id,
            String name,
            String courseCode,
            String description,
            UUID assignmentId,
            Instant dueDate,
            UUID createdBy
    ) {
        this.id = id;
        this.name = name;
        this.courseCode = courseCode;
        this.description = description;
        this.assignmentId = assignmentId;
        this.dueDate = dueDate;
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
    public String getName() { return name; }
    public String getCourseCode() { return courseCode; }
    public String getDescription() { return description; }
    public UUID getAssignmentId() { return assignmentId; }
    public Instant getDueDate() { return dueDate; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setName(String name) { this.name = name; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }
    public void setDescription(String description) { this.description = description; }
    public void setAssignmentId(UUID assignmentId) { this.assignmentId = assignmentId; }
    public void setDueDate(Instant dueDate) { this.dueDate = dueDate; }
    public void touch() { this.updatedAt = Instant.now(); }
}
