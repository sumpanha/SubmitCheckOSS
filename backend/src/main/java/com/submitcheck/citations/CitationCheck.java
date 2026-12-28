package com.submitcheck.citations;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "citation_checks")
public class CitationCheck {

    @Id
    private UUID id;

    @Column(name = "assignment_id", nullable = false)
    private UUID assignmentId;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_style", nullable = false, length = 32)
    private CitationStyle targetStyle;

    @Column(name = "harvard_variant", length = 120)
    private String harvardVariant;

    @Column(name = "in_text_count", nullable = false)
    private int inTextCount;

    @Column(name = "reference_count", nullable = false)
    private int referenceCount;

    @Column(name = "issue_count", nullable = false)
    private int issueCount;

    @Column(name = "issues_json", nullable = false, columnDefinition = "TEXT")
    private String issuesJson;

    @Column(name = "disclaimer_text", nullable = false, columnDefinition = "TEXT")
    private String disclaimerText;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CitationCheck() {}

    public CitationCheck(
            UUID id,
            UUID assignmentId,
            UUID documentId,
            CitationStyle targetStyle,
            String harvardVariant,
            int inTextCount,
            int referenceCount,
            int issueCount,
            String issuesJson,
            String disclaimerText,
            UUID createdBy
    ) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.documentId = documentId;
        this.targetStyle = targetStyle;
        this.harvardVariant = harvardVariant;
        this.inTextCount = inTextCount;
        this.referenceCount = referenceCount;
        this.issueCount = issueCount;
        this.issuesJson = issuesJson;
        this.disclaimerText = disclaimerText;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getAssignmentId() { return assignmentId; }
    public UUID getDocumentId() { return documentId; }
    public CitationStyle getTargetStyle() { return targetStyle; }
    public String getHarvardVariant() { return harvardVariant; }
    public int getInTextCount() { return inTextCount; }
    public int getReferenceCount() { return referenceCount; }
    public int getIssueCount() { return issueCount; }
    public String getIssuesJson() { return issuesJson; }
    public String getDisclaimerText() { return disclaimerText; }
    public Instant getCreatedAt() { return createdAt; }
}
