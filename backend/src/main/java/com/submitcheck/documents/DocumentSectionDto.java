package com.submitcheck.documents;

import java.util.UUID;

public record DocumentSectionDto(
        UUID id,
        int sectionOrder,
        String heading,
        int headingLevel,
        Integer pageNumber,
        int paragraphStart,
        int paragraphEnd,
        int wordCount,
        String contentText
) {
    public static DocumentSectionDto from(DocumentSection section) {
        return new DocumentSectionDto(
                section.getId(),
                section.getSectionOrder(),
                section.getHeading(),
                section.getHeadingLevel(),
                section.getPageNumber(),
                section.getParagraphStart(),
                section.getParagraphEnd(),
                section.getWordCount(),
                section.getContentText()
        );
    }
}
