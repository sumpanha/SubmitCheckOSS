package com.submitcheck.citations;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.documents.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CitationService {

    private final AssignmentService assignmentService;
    private final DocumentRepository documentRepository;
    private final DocumentSectionRepository sectionRepository;
    private final CitationCheckRepository citationRepository;
    private final CitationAnalyzerEngine analyzerEngine;
    private final ObjectMapper objectMapper;

    public CitationService(
            AssignmentService assignmentService,
            DocumentRepository documentRepository,
            DocumentSectionRepository sectionRepository,
            CitationCheckRepository citationRepository,
            CitationAnalyzerEngine analyzerEngine,
            ObjectMapper objectMapper
    ) {
        this.assignmentService = assignmentService;
        this.documentRepository = documentRepository;
        this.sectionRepository = sectionRepository;
        this.citationRepository = citationRepository;
        this.analyzerEngine = analyzerEngine;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CitationDtos.CitationCheckDto runCheck(UUID assignmentId, UUID userId, CitationDtos.RunCitationCheckRequest req) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);

        Document doc = (req.documentId() != null)
                ? documentRepository.findById(req.documentId())
                .filter(d -> d.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."))
                : documentRepository.findFirstByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(assignmentId, DocumentRole.SUBMISSION)
                .orElseThrow(() -> new BadRequestException("MISSING_SUBMISSION_DOCUMENT",
                        "Upload File B (your submission) before running a citation check."));

        List<DocumentSection> sections = sectionRepository.findByDocumentIdOrderBySectionOrderAsc(doc.getId());
        var result = analyzerEngine.analyze(doc.getExtractedText(), sections, req.targetStyle(), req.harvardVariant());

        String issuesJson;
        try {
            issuesJson = objectMapper.writeValueAsString(result.issues());
        } catch (Exception ex) {
            issuesJson = "[]";
        }

        CitationCheck check = new CitationCheck(
                UUID.randomUUID(),
                assignmentId,
                doc.getId(),
                req.targetStyle(),
                req.harvardVariant() != null && !req.harvardVariant().isBlank() ? req.harvardVariant().trim() : null,
                result.inTextCount(),
                result.referenceCount(),
                result.issues().size(),
                issuesJson,
                CitationAnalyzerEngine.DISCLAIMER,
                userId
        );
        citationRepository.save(check);
        return toDto(check, doc.getOriginalFilename(), result.issues());
    }

    @Transactional(readOnly = true)
    public List<CitationDtos.CitationCheckDto> listChecks(UUID assignmentId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        return citationRepository.findByAssignmentIdOrderByCreatedAtDesc(assignmentId)
                .stream()
                .map(c -> {
                    String filename = documentRepository.findById(c.getDocumentId())
                            .map(Document::getOriginalFilename)
                            .orElse("Submission");
                    return toDto(c, filename, parseIssues(c.getIssuesJson()));
                })
                .toList();
    }

    private CitationDtos.CitationCheckDto toDto(
            CitationCheck c,
            String filename,
            List<CitationDtos.CitationIssueDto> issues
    ) {
        return new CitationDtos.CitationCheckDto(
                c.getId(),
                c.getAssignmentId(),
                c.getDocumentId(),
                filename,
                c.getTargetStyle(),
                c.getHarvardVariant(),
                c.getInTextCount(),
                c.getReferenceCount(),
                c.getIssueCount(),
                issues,
                c.getDisclaimerText(),
                c.getCreatedAt()
        );
    }

    private List<CitationDtos.CitationIssueDto> parseIssues(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }
}
