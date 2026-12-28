package com.submitcheck.requirements;

import java.time.Instant;
import java.util.UUID;

public record RequirementItemDto(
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
        boolean userVerified,
        int displayOrder,
        Instant createdAt
) {
    public static RequirementItemDto from(RequirementItem item) {
        return new RequirementItemDto(
                item.getId(),
                item.getAssignmentId(),
                item.getSourceDocumentId(),
                item.getCategory(),
                item.getTitle(),
                item.getDescription(),
                item.getSourceQuote(),
                item.getSourcePage(),
                item.getExpectedValue(),
                item.isMandatory(),
                item.getExtractionSource(),
                item.isUserVerified(),
                item.getDisplayOrder(),
                item.getCreatedAt()
        );
    }
}
