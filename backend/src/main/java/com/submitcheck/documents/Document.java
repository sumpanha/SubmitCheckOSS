package com.submitcheck.documents;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    private UUID id;

    @Column(name = "assignment_id", nullable = false)
    private UUID assignmentId;

    @Column(name = "uploaded_by", nullable = false)
    private UUID uploadedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_role", nullable = false, length = 32)
    private DocumentRole documentRole;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "stored_key", nullable = false, unique = true, length = 512)
    private String storedKey;

    @Column(name = "content_type", nullable = false, length = 128)
    private String contentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_format", nullable = false, length = 16)
    private FileFormat fileFormat;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    @Column(name = "sha256_checksum", nullable = false, length = 64)
    private String sha256Checksum;

    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "parse_status", nullable = false, length = 32)
    private ParseStatus parseStatus = ParseStatus.PENDING;

    @Column(name = "parse_error", columnDefinition = "TEXT")
    private String parseError;

    @Column(name = "extracted_text", columnDefinition = "TEXT")
    private String extractedText;

    @Column(name = "word_count")
    private Integer wordCount;

    @Column(name = "page_count")
    private Integer pageCount;

    @Column(name = "figure_count")
    private Integer figureCount;

    @Column(name = "table_count")
    private Integer tableCount;

    @Column(name = "reference_count")
    private Integer referenceCount;

    @Column(name = "detected_citation_style", length = 32)
    private String detectedCitationStyle;

    @Column(name = "metadata_json", columnDefinition = "TEXT")
    private String metadataJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Document() {}

    public Document(
            UUID id,
            UUID assignmentId,
            UUID uploadedBy,
            DocumentRole documentRole,
            String originalFilename,
            String storedKey,
            String contentType,
            FileFormat fileFormat,
            long fileSizeBytes,
            String sha256Checksum,
            int versionNumber
    ) {
        this.id = id;
        this.assignmentId = assignmentId;
        this.uploadedBy = uploadedBy;
        this.documentRole = documentRole;
        this.originalFilename = originalFilename;
        this.storedKey = storedKey;
        this.contentType = contentType;
        this.fileFormat = fileFormat;
        this.fileSizeBytes = fileSizeBytes;
        this.sha256Checksum = sha256Checksum;
        this.versionNumber = versionNumber;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getAssignmentId() { return assignmentId; }
    public UUID getUploadedBy() { return uploadedBy; }
    public DocumentRole getDocumentRole() { return documentRole; }
    public String getOriginalFilename() { return originalFilename; }
    public String getStoredKey() { return storedKey; }
    public String getContentType() { return contentType; }
    public FileFormat getFileFormat() { return fileFormat; }
    public long getFileSizeBytes() { return fileSizeBytes; }
    public String getSha256Checksum() { return sha256Checksum; }
    public int getVersionNumber() { return versionNumber; }
    public ParseStatus getParseStatus() { return parseStatus; }
    public String getParseError() { return parseError; }
    public String getExtractedText() { return extractedText; }
    public Integer getWordCount() { return wordCount; }
    public Integer getPageCount() { return pageCount; }
    public Integer getFigureCount() { return figureCount; }
    public Integer getTableCount() { return tableCount; }
    public Integer getReferenceCount() { return referenceCount; }
    public String getDetectedCitationStyle() { return detectedCitationStyle; }
    public String getMetadataJson() { return metadataJson; }
    public Instant getCreatedAt() { return createdAt; }

    public void setParseStatus(ParseStatus parseStatus) { this.parseStatus = parseStatus; }
    public void setParseError(String parseError) { this.parseError = parseError; }
    public void setExtractedText(String extractedText) { this.extractedText = extractedText; }
    public void setWordCount(Integer wordCount) { this.wordCount = wordCount; }
    public void setPageCount(Integer pageCount) { this.pageCount = pageCount; }
    public void setFigureCount(Integer figureCount) { this.figureCount = figureCount; }
    public void setTableCount(Integer tableCount) { this.tableCount = tableCount; }
    public void setReferenceCount(Integer referenceCount) { this.referenceCount = referenceCount; }
    public void setDetectedCitationStyle(String detectedCitationStyle) { this.detectedCitationStyle = detectedCitationStyle; }
    public void setMetadataJson(String metadataJson) { this.metadataJson = metadataJson; }
}
