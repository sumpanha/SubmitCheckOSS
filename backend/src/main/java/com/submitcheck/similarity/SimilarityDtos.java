package com.submitcheck.similarity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SimilarityDtos {
    private SimilarityDtos() {}

    public record AddCorpusDocumentRequest(
            @NotBlank @Size(min = 2, max = 255) String title,
            @NotBlank @Size(min = 2, max = 255) String sourceLabel,
            @NotBlank @Size(min = 20, max = 100000) String contentText
    ) {}

    public record CorpusDocumentDto(
            UUID id,
            String title,
            String sourceLabel,
            int wordCount,
            Instant createdAt
    ) {
        public static CorpusDocumentDto from(AuthorizedCorpusDocument d) {
            return new CorpusDocumentDto(d.getId(), d.getTitle(), d.getSourceLabel(), d.getWordCount(), d.getCreatedAt());
        }
    }

    public record SimilarityMatchDto(
            String matchType, // EXACT or NEAR_DUPLICATE
            String matchedSourceTitle,
            String matchedSourceLabel,
            double passageSimilarityPercent,
            String submissionExcerpt,
            String sourceExcerpt
    ) {}

    public record SimilarityCheckDto(
            UUID id,
            UUID assignmentId,
            UUID sourceDocumentId,
            String sourceFilename,
            int comparedDocumentCount,
            double overallSimilarityPercent,
            int exactMatchCount,
            int nearDuplicateCount,
            List<SimilarityMatchDto> matches,
            String scopeDescription,
            String disclaimerText,
            Instant createdAt
    ) {}
}
