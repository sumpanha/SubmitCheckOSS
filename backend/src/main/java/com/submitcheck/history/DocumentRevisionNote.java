package com.submitcheck.history;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_revision_notes")
public class DocumentRevisionNote {

    @Id
    private UUID id;

    @Column(name = "assignment_id", nullable = false)
    private UUID assignmentId;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(name = "author_name", nullable = false, length = 150)
    private String authorName;

    @Column(name = "note_text", nullable = false, columnDefinition = "TEXT")
    private String noteText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected DocumentRevisionNote() {}

    public DocumentRevisionNote(
            UUID id,
            UUID assignmentId,
            UUID documentId,
            UUID authorId,
            String authorName,
            String noteText
    ) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.documentId = documentId;
        this.authorId = authorId;
        this.authorName = authorName;
        this.noteText = noteText;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getAssignmentId() { return assignmentId; }
    public UUID getDocumentId() { return documentId; }
    public UUID getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public String getNoteText() { return noteText; }
    public Instant getCreatedAt() { return createdAt; }
}
