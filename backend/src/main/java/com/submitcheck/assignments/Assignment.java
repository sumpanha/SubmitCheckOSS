package com.submitcheck.assignments;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "assignments")
public class Assignment {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "course_code", length = 64)
    private String courseCode;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "due_date")
    private Instant dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AssignmentStatus status = AssignmentStatus.DRAFT;

    @Column(name = "requirements_confirmed", nullable = false)
    private boolean requirementsConfirmed = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Assignment() {}

    public Assignment(UUID id, UUID ownerId, String title, String courseCode, String description, Instant dueDate) {
        this.id = id;
        this.ownerId = ownerId;
        this.title = title;
        this.courseCode = courseCode;
        this.description = description;
        this.dueDate = dueDate;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getTitle() { return title; }
    public String getCourseCode() { return courseCode; }
    public String getDescription() { return description; }
    public Instant getDueDate() { return dueDate; }
    public AssignmentStatus getStatus() { return status; }
    public boolean isRequirementsConfirmed() { return requirementsConfirmed; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setTitle(String title) { this.title = title; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }
    public void setDescription(String description) { this.description = description; }
    public void setDueDate(Instant dueDate) { this.dueDate = dueDate; }
    public void setStatus(AssignmentStatus status) { this.status = status; }
    public void setRequirementsConfirmed(boolean requirementsConfirmed) { this.requirementsConfirmed = requirementsConfirmed; }
    public void touch() { this.updatedAt = Instant.now(); }
}
