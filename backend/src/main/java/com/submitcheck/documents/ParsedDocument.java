package com.submitcheck.documents;

import java.util.List;

public record ParsedDocument(
        String extractedText,
        int wordCount,
        int pageCount,
        int figureCount,
        int tableCount,
        int referenceCount,
        String detectedCitationStyle,
        String metadataJson,
        List<ParsedSection> sections
) {
    public record ParsedSection(
            int sectionOrder,
            String heading,
            int headingLevel,
            Integer pageNumber,
            int paragraphStart,
            int paragraphEnd,
            int wordCount,
            String contentText
    ) {}
}
