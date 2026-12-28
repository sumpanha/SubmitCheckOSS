package com.submitcheck.documents;

import com.submitcheck.assignments.Assignment;
import com.submitcheck.assignments.AssignmentRepository;
import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.assignments.AssignmentStatus;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private final AssignmentService assignmentService;
    private final AssignmentRepository assignmentRepository;
    private final DocumentRepository documentRepository;
    private final DocumentSectionRepository sectionRepository;
    private final FileValidationService validationService;
    private final MalwareScanner malwareScanner;
    private final StorageService storageService;
    private final DocumentParserService parserService;

    public DocumentService(
            AssignmentService assignmentService,
            AssignmentRepository assignmentRepository,
            DocumentRepository documentRepository,
            DocumentSectionRepository sectionRepository,
            FileValidationService validationService,
            MalwareScanner malwareScanner,
            StorageService storageService,
            DocumentParserService parserService
    ) {
        this.assignmentService = assignmentService;
        this.assignmentRepository = assignmentRepository;
        this.documentRepository = documentRepository;
        this.sectionRepository = sectionRepository;
        this.validationService = validationService;
        this.malwareScanner = malwareScanner;
        this.storageService = storageService;
        this.parserService = parserService;
    }

    @Transactional
    public DocumentDetailDto upload(UUID assignmentId, UUID userId, DocumentRole role, MultipartFile file) {
        Assignment assignment = assignmentService.requireOwnedAssignment(assignmentId, userId);

        FileValidationService.ValidatedFile validated = validationService.validate(file);
        malwareScanner.scan(validated.sanitizedFilename(), validated.bytes());

        UUID docId = UUID.randomUUID();
        String storageKey = assignmentId + "/" + docId + "." + validated.format().name().toLowerCase(Locale.ROOT);
        storageService.store(storageKey, validated.bytes());

        int nextVersion = documentRepository.countByAssignmentIdAndDocumentRole(assignmentId, role) + 1;

        Document document = new Document(
                docId,
                assignmentId,
                userId,
                role,
                validated.sanitizedFilename(),
                storageKey,
                validated.canonicalContentType(),
                validated.format(),
                validated.bytes().length,
                validated.sha256Checksum(),
                nextVersion
        );

        List<DocumentSection> savedSections = List.of();
        try {
            ParsedDocument parsed = parserService.parse(validated.format(), validated.bytes());
            document.setParseStatus(ParseStatus.PARSED);
            document.setExtractedText(parsed.extractedText());
            document.setWordCount(parsed.wordCount());
            document.setPageCount(parsed.pageCount());
            document.setFigureCount(parsed.figureCount());
            document.setTableCount(parsed.tableCount());
            document.setReferenceCount(parsed.referenceCount());
            document.setDetectedCitationStyle(parsed.detectedCitationStyle());
            document.setMetadataJson(parsed.metadataJson());
            documentRepository.save(document);

            savedSections = parsed.sections().stream()
                    .map(s -> new DocumentSection(
                            UUID.randomUUID(),
                            docId,
                            s.sectionOrder(),
                            s.heading(),
                            s.headingLevel(),
                            s.pageNumber(),
                            s.paragraphStart(),
                            s.paragraphEnd(),
                            s.wordCount(),
                            s.contentText()
                    ))
                    .toList();
            sectionRepository.saveAll(savedSections);
        } catch (Exception ex) {
            log.warn("Document parsing failed for {}: {}", validated.sanitizedFilename(), ex.getMessage());
            document.setParseStatus(ParseStatus.FAILED);
            document.setParseError("Could not parse document content: " + ex.getMessage());
            documentRepository.save(document);
        }

        if (role == DocumentRole.REQUIREMENT && assignment.getStatus() == AssignmentStatus.DRAFT) {
            assignment.setStatus(AssignmentStatus.REQUIREMENTS_REVIEW);
        }
        assignment.touch();
        assignmentRepository.save(assignment);

        return new DocumentDetailDto(
                DocumentDto.from(document),
                savedSections.stream().map(DocumentSectionDto::from).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<DocumentDto> listForAssignment(UUID assignmentId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        return documentRepository.findByAssignmentIdOrderByCreatedAtDesc(assignmentId)
                .stream()
                .map(DocumentDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentDetailDto getDetail(UUID assignmentId, UUID documentId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        Document doc = documentRepository.findById(documentId)
                .filter(d -> d.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
        List<DocumentSectionDto> sections = sectionRepository.findByDocumentIdOrderBySectionOrderAsc(documentId)
                .stream()
                .map(DocumentSectionDto::from)
                .toList();
        return new DocumentDetailDto(DocumentDto.from(doc), sections);
    }

    @Transactional
    public void delete(UUID assignmentId, UUID documentId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        Document doc = documentRepository.findById(documentId)
                .filter(d -> d.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
        String key = doc.getStoredKey();
        documentRepository.delete(doc);
        storageService.delete(key);
    }
}
