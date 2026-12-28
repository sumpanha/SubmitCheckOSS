package com.submitcheck.requirements;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "requirement_items")
public class RequirementItem {

    @Id
    private UUID id;

    @Column(name = "assignment_id", nullable = false)
    private UUID assignmentId;

    @Column(name = "source_document_id")
    private UUID sourceDocumentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 48)
    private RequirementCategory category;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "source_quote", columnDefinition = "TEXT")
    private String sourceQuote;

    @Column(name = "source_page")
    private Integer sourcePage;

    @Column(name = "expected_value", length = 255)
    private String expectedValue;

    @Column(nullable = false)
    private boolean mandatory = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_source", nullable = false, length = 32)
    private ExtractionSource extractionSource = ExtractionSource.RULE_ENGINE;

    @Column(name = "user_verified", nullable = false)
    private boolean userVerified = false;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RequirementItem() {}

    public RequirementItem(
            UUID id,
            UUID assignmentId,
            UUID sourceDocumentId,
            RequirementCategory category,
            String title,
            String description,
            String sourceQuote,
            Integer sourcePage,
            String expectedValue,
            boolean mandatory,
            ExtractionSource extractionSource,
            int displayOrder
    ) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.sourceDocumentId = sourceDocumentId;
        this.category = category;
        this.title = title;
        this.description = description;
        this.sourceQuote = sourceQuote;
        this.sourcePage = sourcePage;
        this.expectedValue = expectedValue;
        this.mandatory = mandatory;
        this.extractionSource = extractionSource;
        this.displayOrder = displayOrder;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getAssignmentId() { return assignmentId; }
    public UUID getSourceDocumentId() { return sourceDocumentId; }
    public RequirementCategory getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getSourceQuote() { return sourceQuote; }
    public Integer getSourcePage() { return sourcePage; }
    public String getExpectedValue() { return expectedValue; }
    public boolean isMandatory() { return mandatory; }
    public ExtractionSource getExtractionSource() { return extractionSource; }
    public boolean isUserVerified() { return userVerified; }
    public int getDisplayOrder() { return displayOrder; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setCategory(RequirementCategory category) { this.category = category; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setExpectedValue(String expectedValue) { this.expectedValue = expectedValue; }
    public void setMandatory(boolean mandatory) { this.mandatory = mandatory; }
    public void setUserVerified(boolean userVerified) { this.userVerified = userVerified; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
