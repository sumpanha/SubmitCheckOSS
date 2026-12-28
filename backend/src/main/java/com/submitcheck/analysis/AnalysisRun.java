package com.submitcheck.analysis;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analysis_runs")
public class AnalysisRun {

    @Id
    private UUID id;

    @Column(name = "assignment_id", nullable = false)
    private UUID assignmentId;

    @Column(name = "requirement_document_id")
    private UUID requirementDocumentId;

    @Column(name = "submission_document_id", nullable = false)
    private UUID submissionDocumentId;

    @Column(name = "triggered_by", nullable = false)
    private UUID triggeredBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AnalysisStatus status;

    @Column(name = "engine_version", nullable = false, length = 32)
    private String engineVersion;

    @Column(name = "met_count", nullable = false)
    private int metCount;

    @Column(name = "partially_met_count", nullable = false)
    private int partiallyMetCount;

    @Column(name = "not_met_count", nullable = false)
    private int notMetCount;

    @Column(name = "manual_review_count", nullable = false)
    private int manualReviewCount;

    @Column(name = "unable_to_determine_count", nullable = false)
    private int unableToDetermineCount;

    @Column(name = "summary_text", columnDefinition = "TEXT")
    private String summaryText;

    @Column(name = "disclaimer_text", nullable = false, columnDefinition = "TEXT")
    private String disclaimerText;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected AnalysisRun() {}

    public AnalysisRun(
            UUID id,
            UUID assignmentId,
            UUID requirementDocumentId,
            UUID submissionDocumentId,
            UUID triggeredBy,
            String engineVersion,
            String disclaimerText
    ) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.requirementDocumentId = requirementDocumentId;
        this.submissionDocumentId = submissionDocumentId;
        this.triggeredBy = triggeredBy;
        this.status = AnalysisStatus.RUNNING;
        this.engineVersion = engineVersion;
        this.disclaimerText = disclaimerText;
        this.startedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getAssignmentId() { return assignmentId; }
    public UUID getRequirementDocumentId() { return requirementDocumentId; }
    public UUID getSubmissionDocumentId() { return submissionDocumentId; }
    public UUID getTriggeredBy() { return triggeredBy; }
    public AnalysisStatus getStatus() { return status; }
    public String getEngineVersion() { return engineVersion; }
    public int getMetCount() { return metCount; }
    public int getPartiallyMetCount() { return partiallyMetCount; }
    public int getNotMetCount() { return notMetCount; }
    public int getManualReviewCount() { return manualReviewCount; }
    public int getUnableToDetermineCount() { return unableToDetermineCount; }
    public String getSummaryText() { return summaryText; }
    public String getDisclaimerText() { return disclaimerText; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }

    public void complete(
            int metCount,
            int partiallyMetCount,
            int notMetCount,
            int manualReviewCount,
            int unableToDetermineCount,
            String summaryText
    ) {
        this.status = AnalysisStatus.COMPLETED;
        this.metCount = metCount;
        this.partiallyMetCount = partiallyMetCount;
        this.notMetCount = notMetCount;
        this.manualReviewCount = manualReviewCount;
        this.unableToDetermineCount = unableToDetermineCount;
        this.summaryText = summaryText;
        this.completedAt = Instant.now();
    }
}
