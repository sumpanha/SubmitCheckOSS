package com.submitcheck.history;

import com.submitcheck.documents.FileFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RevisionHistoryDtos {
    private RevisionHistoryDtos() {}

    public record AddRevisionNoteRequest(
            @NotNull UUID documentId,
            @NotBlank @Size(min = 2, max = 2000) String noteText
    ) {}

    public record RevisionNoteDto(
            UUID id,
            UUID documentId,
            String authorName,
            String noteText,
            Instant createdAt
    ) {
        public static RevisionNoteDto from(DocumentRevisionNote n) {
            return new RevisionNoteDto(n.getId(), n.getDocumentId(), n.getAuthorName(), n.getNoteText(), n.getCreatedAt());
        }
    }

    public record RevisionVersionDto(
            UUID documentId,
            int versionNumber,
            String originalFilename,
            FileFormat fileFormat,
            int wordCount,
            int pageCount,
            Integer wordCountDeltaFromPrevious,
            String changeSummary,
            Instant uploadedAt,
            List<RevisionNoteDto> notes
    ) {}

    public record RevisionTimelineDto(
            UUID assignmentId,
            List<RevisionVersionDto> versions,
            String authorshipDisclaimer
    ) {}

    public record VersionDiffDto(
            UUID fromDocumentId,
            int fromVersion,
            String fromFilename,
            UUID toDocumentId,
            int toVersion,
            String toFilename,
            int wordDelta,
            int pageDelta,
            List<String> addedHeadings,
            List<String> removedHeadings,
            List<String> addedSampleLines,
            List<String> removedSampleLines,
            String summary
    ) {}
}
