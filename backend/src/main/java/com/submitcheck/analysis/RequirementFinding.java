package com.submitcheck.analysis;

import com.submitcheck.requirements.RequirementCategory;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "requirement_findings")
public class RequirementFinding {

    @Id
    private UUID id;

    @Column(name = "analysis_run_id", nullable = false)
    private UUID analysisRunId;

    @Column(name = "requirement_item_id")
    private UUID requirementItemId;

    @Column(name = "requirement_title", nullable = false, length = 255)
    private String requirementTitle;

    @Enumerated(EnumType.STRING)
    @Column(name = "requirement_category", nullable = false, length = 48)
    private RequirementCategory requirementCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private FindingStatus status;

    @Column(name = "check_method", nullable = false, length = 64)
    private String checkMethod;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String explanation;

    @Column(name = "evidence_excerpt", columnDefinition = "TEXT")
    private String evidenceExcerpt;

    @Column(name = "evidence_page")
    private Integer evidencePage;

    @Column(name = "evidence_heading", length = 300)
    private String evidenceHeading;

    @Column(name = "evidence_paragraph_index")
    private Integer evidenceParagraphIndex;

    @Column(columnDefinition = "TEXT")
    private String recommendation;

    @Column(name = "ai_assisted", nullable = false)
    private boolean aiAssisted = false;

    protected RequirementFinding() {}

    public RequirementFinding(
            UUID id,
            UUID analysisRunId,
            UUID requirementItemId,
            String requirementTitle,
            RequirementCategory requirementCategory,
            FindingStatus status,
            String checkMethod,
            String explanation,
            String evidenceExcerpt,
            Integer evidencePage,
            String evidenceHeading,
            Integer evidenceParagraphIndex,
            String recommendation,
            boolean aiAssisted
    ) {
        this.id = id;
        this.analysisRunId = analysisRunId;
        this.requirementItemId = requirementItemId;
        this.requirementTitle = requirementTitle;
        this.requirementCategory = requirementCategory;
        this.status = status;
        this.checkMethod = checkMethod;
        this.explanation = explanation;
        this.evidenceExcerpt = evidenceExcerpt;
        this.evidencePage = evidencePage;
        this.evidenceHeading = evidenceHeading;
        this.evidenceParagraphIndex = evidenceParagraphIndex;
        this.recommendation = recommendation;
        this.aiAssisted = aiAssisted;
    }

    public UUID getId() { return id; }
    public UUID getAnalysisRunId() { return analysisRunId; }
    public UUID getRequirementItemId() { return requirementItemId; }
    public String getRequirementTitle() { return requirementTitle; }
    public RequirementCategory getRequirementCategory() { return requirementCategory; }
    public FindingStatus getStatus() { return status; }
    public String getCheckMethod() { return checkMethod; }
    public String getExplanation() { return explanation; }
    public String getEvidenceExcerpt() { return evidenceExcerpt; }
    public Integer getEvidencePage() { return evidencePage; }
    public String getEvidenceHeading() { return evidenceHeading; }
    public Integer getEvidenceParagraphIndex() { return evidenceParagraphIndex; }
    public String getRecommendation() { return recommendation; }
    public boolean isAiAssisted() { return aiAssisted; }
}
