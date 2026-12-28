package com.submitcheck.analysis;

import com.submitcheck.documents.DocumentDto;
import com.submitcheck.documents.DocumentSectionDto;
import com.submitcheck.requirements.RequirementCategory;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AnalysisDtos {
    private AnalysisDtos() {}

    public record RunAnalysisRequest(
            UUID submissionDocumentId
    ) {}

    public record FindingDto(
            UUID id,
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
        public static FindingDto from(RequirementFinding f) {
            return new FindingDto(
                    f.getId(),
                    f.getRequirementItemId(),
                    f.getRequirementTitle(),
                    f.getRequirementCategory(),
                    f.getStatus(),
                    f.getCheckMethod(),
                    f.getExplanation(),
                    f.getEvidenceExcerpt(),
                    f.getEvidencePage(),
                    f.getEvidenceHeading(),
                    f.getEvidenceParagraphIndex(),
                    f.getRecommendation(),
                    f.isAiAssisted()
            );
        }
    }

    public record AnalysisSummaryDto(
            UUID id,
            UUID assignmentId,
            String assignmentTitle,
            UUID submissionDocumentId,
            String submissionFilename,
            AnalysisStatus status,
            String engineVersion,
            int metCount,
            int partiallyMetCount,
            int notMetCount,
            int manualReviewCount,
            int unableToDetermineCount,
            String summaryText,
            String disclaimerText,
            Instant startedAt,
            Instant completedAt
    ) {
        public static AnalysisSummaryDto from(AnalysisRun run, String assignmentTitle, String submissionFilename) {
            return new AnalysisSummaryDto(
                    run.getId(),
                    run.getAssignmentId(),
                    assignmentTitle,
                    run.getSubmissionDocumentId(),
                    submissionFilename,
                    run.getStatus(),
                    run.getEngineVersion(),
                    run.getMetCount(),
                    run.getPartiallyMetCount(),
                    run.getNotMetCount(),
                    run.getManualReviewCount(),
                    run.getUnableToDetermineCount(),
                    run.getSummaryText(),
                    run.getDisclaimerText(),
                    run.getStartedAt(),
                    run.getCompletedAt()
            );
        }
    }

    public record AnalysisDetailDto(
            AnalysisSummaryDto run,
            DocumentDto submissionDocument,
            List<DocumentSectionDto> submissionSections,
            List<FindingDto> findings
    ) {}
}
