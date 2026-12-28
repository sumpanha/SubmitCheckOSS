package com.submitcheck.similarity;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.assignments.Assignment;
import com.submitcheck.assignments.AssignmentRepository;
import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.documents.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class SimilarityService {

    private final AssignmentService assignmentService;
    private final AssignmentRepository assignmentRepository;
    private final DocumentRepository documentRepository;
    private final AuthorizedCorpusDocumentRepository corpusRepository;
    private final SimilarityCheckRepository checkRepository;
    private final SimilarityEngine engine;
    private final ObjectMapper objectMapper;

    public SimilarityService(
            AssignmentService assignmentService,
            AssignmentRepository assignmentRepository,
            DocumentRepository documentRepository,
            AuthorizedCorpusDocumentRepository corpusRepository,
            SimilarityCheckRepository checkRepository,
            SimilarityEngine engine,
            ObjectMapper objectMapper
    ) {
        this.assignmentService = assignmentService;
        this.assignmentRepository = assignmentRepository;
        this.documentRepository = documentRepository;
        this.corpusRepository = corpusRepository;
        this.checkRepository = checkRepository;
        this.engine = engine;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SimilarityDtos.CorpusDocumentDto addCorpusDocument(
            UUID assignmentId,
            UUID userId,
            SimilarityDtos.AddCorpusDocumentRequest req
    ) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        int words = DocumentParserService.countWords(req.contentText());
        AuthorizedCorpusDocument doc = new AuthorizedCorpusDocument(
                UUID.randomUUID(),
                userId,
                assignmentId,
                req.title().trim(),
                req.sourceLabel().trim(),
                req.contentText().trim(),
                words
        );
        return SimilarityDtos.CorpusDocumentDto.from(corpusRepository.save(doc));
    }

    @Transactional(readOnly = true)
    public List<SimilarityDtos.CorpusDocumentDto> listCorpus(UUID userId) {
        return corpusRepository.findByOwnerIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(SimilarityDtos.CorpusDocumentDto::from)
                .toList();
    }

    @Transactional
    public void deleteCorpusDocument(UUID corpusId, UUID userId) {
        AuthorizedCorpusDocument doc = corpusRepository.findById(corpusId)
                .filter(d -> d.getOwnerId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Authorized corpus source not found."));
        corpusRepository.delete(doc);
    }

    @Transactional
    public SimilarityDtos.SimilarityCheckDto runSimilarityCheck(UUID assignmentId, UUID userId, UUID submissionDocumentId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);

        Document submission = (submissionDocumentId != null)
                ? documentRepository.findById(submissionDocumentId)
                .filter(d -> d.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Submission document not found."))
                : documentRepository.findFirstByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(assignmentId, DocumentRole.SUBMISSION)
                .orElseThrow(() -> new BadRequestException("MISSING_SUBMISSION_DOCUMENT",
                        "Upload File B (your submission) before running a similarity check."));

        List<SimilarityEngine.ComparisonSource> sources = new ArrayList<>();

        // 1. User-authorized local corpus sources
        List<AuthorizedCorpusDocument> corpusDocs = corpusRepository.findByOwnerIdOrderByCreatedAtDesc(userId);
        for (AuthorizedCorpusDocument c : corpusDocs) {
            sources.add(new SimilarityEngine.ComparisonSource(c.getTitle(), "Authorized Collection · " + c.getSourceLabel(), c.getContentText()));
        }

        // 2. Other user-owned uploaded documents (excluding the exact file being checked)
        int otherUploadedCount = 0;
        for (Assignment a : assignmentRepository.findByOwnerIdOrderByUpdatedAtDesc(userId)) {
            for (Document d : documentRepository.findByAssignmentIdOrderByCreatedAtDesc(a.getId())) {
                if (!d.getId().equals(submission.getId())
                        && d.getParseStatus() == ParseStatus.PARSED
                        && d.getExtractedText() != null
                        && !d.getExtractedText().isBlank()) {
                    sources.add(new SimilarityEngine.ComparisonSource(
                            d.getOriginalFilename(),
                            "Uploaded " + d.getDocumentRole() + " · " + a.getTitle(),
                            d.getExtractedText()
                    ));
                    otherUploadedCount++;
                }
            }
        }

        var result = engine.compare(submission.getExtractedText(), sources);
        String scope = String.format(
                "Compared against %d authorized local collection source(s) and %d other uploaded document(s) in your workspace.",
                corpusDocs.size(), otherUploadedCount
        );

        String matchesJson;
        try {
            matchesJson = objectMapper.writeValueAsString(result.matches());
        } catch (Exception ex) {
            matchesJson = "[]";
        }

        SimilarityCheck check = new SimilarityCheck(
                UUID.randomUUID(),
                assignmentId,
                submission.getId(),
                sources.size(),
                result.overallSimilarityPercent(),
                result.exactMatchCount(),
                result.nearDuplicateCount(),
                matchesJson,
                scope,
                SimilarityEngine.DISCLAIMER,
                userId
        );
        checkRepository.save(check);
        return toDto(check, submission.getOriginalFilename(), result.matches());
    }

    @Transactional(readOnly = true)
    public List<SimilarityDtos.SimilarityCheckDto> listChecks(UUID assignmentId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        return checkRepository.findByAssignmentIdOrderByCreatedAtDesc(assignmentId)
                .stream()
                .map(c -> {
                    String name = documentRepository.findById(c.getSourceDocumentId())
                            .map(Document::getOriginalFilename)
                            .orElse("Submission");
                    return toDto(c, name, parseMatches(c.getMatchesJson()));
                })
                .toList();
    }

    private SimilarityDtos.SimilarityCheckDto toDto(
            SimilarityCheck c,
            String filename,
            List<SimilarityDtos.SimilarityMatchDto> matches
    ) {
        return new SimilarityDtos.SimilarityCheckDto(
                c.getId(),
                c.getAssignmentId(),
                c.getSourceDocumentId(),
                filename,
                c.getComparedDocumentCount(),
                c.getOverallSimilarityPercent(),
                c.getExactMatchCount(),
                c.getNearDuplicateCount(),
                matches,
                c.getScopeDescription(),
                c.getDisclaimerText(),
                c.getCreatedAt()
        );
    }

    private List<SimilarityDtos.SimilarityMatchDto> parseMatches(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }
}
