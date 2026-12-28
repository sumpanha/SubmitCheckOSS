package com.submitcheck.documents;

import java.time.Instant;
import java.util.UUID;

public record DocumentDto(
        UUID id,
        UUID assignmentId,
        DocumentRole documentRole,
        String originalFilename,
        String contentType,
        FileFormat fileFormat,
        long fileSizeBytes,
        int versionNumber,
        ParseStatus parseStatus,
        String parseError,
        Integer wordCount,
        Integer pageCount,
        Integer figureCount,
        Integer tableCount,
        Integer referenceCount,
        String detectedCitationStyle,
        String metadataJson,
        Instant createdAt
) {
    public static DocumentDto from(Document doc) {
        return new DocumentDto(
                doc.getId(),
                doc.getAssignmentId(),
                doc.getDocumentRole(),
                doc.getOriginalFilename(),
                doc.getContentType(),
                doc.getFileFormat(),
                doc.getFileSizeBytes(),
                doc.getVersionNumber(),
                doc.getParseStatus(),
                doc.getParseError(),
                doc.getWordCount(),
                doc.getPageCount(),
                doc.getFigureCount(),
                doc.getTableCount(),
                doc.getReferenceCount(),
                doc.getDetectedCitationStyle(),
                doc.getMetadataJson(),
                doc.getCreatedAt()
        );
    }
}
