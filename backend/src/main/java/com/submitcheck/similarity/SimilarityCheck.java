package com.submitcheck.similarity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "similarity_checks")
public class SimilarityCheck {

    @Id
    private UUID id;

    @Column(name = "assignment_id", nullable = false)
    private UUID assignmentId;

    @Column(name = "source_document_id", nullable = false)
    private UUID sourceDocumentId;

    @Column(name = "compared_document_count", nullable = false)
    private int comparedDocumentCount;

    @Column(name = "overall_similarity_percent", nullable = false)
    private double overallSimilarityPercent;

    @Column(name = "exact_match_count", nullable = false)
    private int exactMatchCount;

    @Column(name = "near_duplicate_count", nullable = false)
    private int nearDuplicateCount;

    @Column(name = "matches_json", nullable = false, columnDefinition = "TEXT")
    private String matchesJson;

    @Column(name = "scope_description", nullable = false, columnDefinition = "TEXT")
    private String scopeDescription;

    @Column(name = "disclaimer_text", nullable = false, columnDefinition = "TEXT")
    private String disclaimerText;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SimilarityCheck() {}

    public SimilarityCheck(
            UUID id,
            UUID assignmentId,
            UUID sourceDocumentId,
            int comparedDocumentCount,
            double overallSimilarityPercent,
            int exactMatchCount,
            int nearDuplicateCount,
            String matchesJson,
            String scopeDescription,
            String disclaimerText,
            UUID createdBy
    ) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.sourceDocumentId = sourceDocumentId;
        this.comparedDocumentCount = comparedDocumentCount;
        this.overallSimilarityPercent = overallSimilarityPercent;
        this.exactMatchCount = exactMatchCount;
        this.nearDuplicateCount = nearDuplicateCount;
        this.matchesJson = matchesJson;
        this.scopeDescription = scopeDescription;
        this.disclaimerText = disclaimerText;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getAssignmentId() { return assignmentId; }
    public UUID getSourceDocumentId() { return sourceDocumentId; }
    public int getComparedDocumentCount() { return comparedDocumentCount; }
    public double getOverallSimilarityPercent() { return overallSimilarityPercent; }
    public int getExactMatchCount() { return exactMatchCount; }
    public int getNearDuplicateCount() { return nearDuplicateCount; }
    public String getMatchesJson() { return matchesJson; }
    public String getScopeDescription() { return scopeDescription; }
    public String getDisclaimerText() { return disclaimerText; }
    public Instant getCreatedAt() { return createdAt; }
}
