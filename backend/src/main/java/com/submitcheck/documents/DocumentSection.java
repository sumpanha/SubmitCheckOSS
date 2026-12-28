package com.submitcheck.documents;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "document_sections")
public class DocumentSection {

    @Id
    private UUID id;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Column(name = "section_order", nullable = false)
    private int sectionOrder;

    @Column(nullable = false, length = 300)
    private String heading;

    @Column(name = "heading_level", nullable = false)
    private int headingLevel = 1;

    @Column(name = "page_number")
    private Integer pageNumber;

    @Column(name = "paragraph_start", nullable = false)
    private int paragraphStart;

    @Column(name = "paragraph_end", nullable = false)
    private int paragraphEnd;

    @Column(name = "word_count", nullable = false)
    private int wordCount;

    @Column(name = "content_text", nullable = false, columnDefinition = "TEXT")
    private String contentText;

    protected DocumentSection() {}

    public DocumentSection(
            UUID id,
            UUID documentId,
            int sectionOrder,
            String heading,
            int headingLevel,
            Integer pageNumber,
            int paragraphStart,
            int paragraphEnd,
            int wordCount,
            String contentText
    ) {
        this.id = id;
        this.documentId = documentId;
        this.sectionOrder = sectionOrder;
        this.heading = heading;
        this.headingLevel = headingLevel;
        this.pageNumber = pageNumber;
        this.paragraphStart = paragraphStart;
        this.paragraphEnd = paragraphEnd;
        this.wordCount = wordCount;
        this.contentText = contentText;
    }

    public UUID getId() { return id; }
    public UUID getDocumentId() { return documentId; }
    public int getSectionOrder() { return sectionOrder; }
    public String getHeading() { return heading; }
    public int getHeadingLevel() { return headingLevel; }
    public Integer getPageNumber() { return pageNumber; }
    public int getParagraphStart() { return paragraphStart; }
    public int getParagraphEnd() { return paragraphEnd; }
    public int getWordCount() { return wordCount; }
    public String getContentText() { return contentText; }
}
