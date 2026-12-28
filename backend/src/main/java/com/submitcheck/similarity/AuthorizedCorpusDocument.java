package com.submitcheck.similarity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "authorized_corpus_documents")
public class AuthorizedCorpusDocument {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "assignment_id")
    private UUID assignmentId;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "source_label", nullable = false, length = 255)
    private String sourceLabel;

    @Column(name = "content_text", nullable = false, columnDefinition = "TEXT")
    private String contentText;

    @Column(name = "word_count", nullable = false)
    private int wordCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AuthorizedCorpusDocument() {}

    public AuthorizedCorpusDocument(
            UUID id,
            UUID ownerId,
            UUID assignmentId,
            String title,
            String sourceLabel,
            String contentText,
            int wordCount
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.assignmentId = assignmentId;
        this.title = title;
        this.sourceLabel = sourceLabel;
        this.contentText = contentText;
        this.wordCount = wordCount;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public UUID getAssignmentId() { return assignmentId; }
    public String getTitle() { return title; }
    public String getSourceLabel() { return sourceLabel; }
    public String getContentText() { return contentText; }
    public int getWordCount() { return wordCount; }
    public Instant getCreatedAt() { return createdAt; }
}
