package com.submitcheck.presentations;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "presentation_plans")
public class PresentationPlan {

    @Id
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "assignment_id")
    private UUID assignmentId;

    @Column(name = "source_document_id")
    private UUID sourceDocumentId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "total_duration_minutes", nullable = false)
    private int totalDurationMinutes = 12;

    @Column(name = "practice_checklist_json", nullable = false, columnDefinition = "TEXT")
    private String practiceChecklistJson;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PresentationPlan() {}

    public PresentationPlan(
            UUID id,
            UUID groupId,
            UUID assignmentId,
            UUID sourceDocumentId,
            String title,
            int totalDurationMinutes,
            String practiceChecklistJson,
            UUID createdBy
    ) {
        this.id = id;
        this.groupId = groupId;
        this.assignmentId = assignmentId;
        this.sourceDocumentId = sourceDocumentId;
        this.title = title;
        this.totalDurationMinutes = totalDurationMinutes;
        this.practiceChecklistJson = practiceChecklistJson;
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
    public UUID getAssignmentId() { return assignmentId; }
    public UUID getSourceDocumentId() { return sourceDocumentId; }
    public String getTitle() { return title; }
    public int getTotalDurationMinutes() { return totalDurationMinutes; }
    public String getPracticeChecklistJson() { return practiceChecklistJson; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setTotalDurationMinutes(int totalDurationMinutes) { this.totalDurationMinutes = totalDurationMinutes; }
    public void touch() { this.updatedAt = Instant.now(); }
}
