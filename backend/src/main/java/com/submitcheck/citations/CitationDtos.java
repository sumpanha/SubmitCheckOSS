package com.submitcheck.citations;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CitationDtos {
    private CitationDtos() {}

    public record RunCitationCheckRequest(
            @NotNull CitationStyle targetStyle,
            @Size(max = 120) String harvardVariant,
            UUID documentId
    ) {}

    public record CitationIssueDto(
            CitationIssueType type,
            String severity,
            String excerpt,
            String message,
            String suggestedFix
    ) {}

    public record CitationCheckDto(
            UUID id,
            UUID assignmentId,
            UUID documentId,
            String documentFilename,
            CitationStyle targetStyle,
            String harvardVariant,
            int inTextCount,
            int referenceCount,
            int issueCount,
            List<CitationIssueDto> issues,
            String disclaimerText,
            Instant createdAt
    ) {}
}
