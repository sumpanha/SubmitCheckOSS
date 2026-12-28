package com.submitcheck.requirements;

import com.submitcheck.assignments.Assignment;
import com.submitcheck.assignments.AssignmentRepository;
import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.assignments.AssignmentStatus;
import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.documents.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class RequirementService {

    private final AssignmentService assignmentService;
    private final AssignmentRepository assignmentRepository;
    private final DocumentRepository documentRepository;
    private final DocumentSectionRepository sectionRepository;
    private final RequirementItemRepository requirementRepository;
    private final RequirementExtractionEngine extractionEngine;

    public RequirementService(
            AssignmentService assignmentService,
            AssignmentRepository assignmentRepository,
            DocumentRepository documentRepository,
            DocumentSectionRepository sectionRepository,
            RequirementItemRepository requirementRepository,
            RequirementExtractionEngine extractionEngine
    ) {
        this.assignmentService = assignmentService;
        this.assignmentRepository = assignmentRepository;
        this.documentRepository = documentRepository;
        this.sectionRepository = sectionRepository;
        this.requirementRepository = requirementRepository;
        this.extractionEngine = extractionEngine;
    }

    @Transactional
    public List<RequirementItemDto> extractFromRequirementDocument(UUID assignmentId, UUID userId, UUID documentId) {
        Assignment assignment = assignmentService.requireOwnedAssignment(assignmentId, userId);

        Document reqDoc;
        if (documentId != null) {
            reqDoc = documentRepository.findById(documentId)
                    .filter(d -> d.getAssignmentId().equals(assignmentId) && d.getDocumentRole() == DocumentRole.REQUIREMENT)
                    .orElseThrow(() -> new ResourceNotFoundException("Requirement document not found."));
        } else {
            reqDoc = documentRepository
                    .findFirstByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(assignmentId, DocumentRole.REQUIREMENT)
                    .orElseThrow(() -> new BadRequestException("MISSING_REQUIREMENT_DOCUMENT",
                            "Please upload File A (Assignment Requirements) before extracting requirements."));
        }

        if (reqDoc.getParseStatus() != ParseStatus.PARSED) {
            throw new BadRequestException("DOCUMENT_NOT_PARSED",
                    "The requirement document could not be parsed cleanly. Please upload a readable PDF, DOCX, or TXT file.");
        }

        List<DocumentSection> sections = sectionRepository.findByDocumentIdOrderBySectionOrderAsc(reqDoc.getId());
        List<RequirementItem> extracted = extractionEngine.extract(assignmentId, reqDoc, sections);

        // Replace previous rule-extracted items while keeping manually created ones
        requirementRepository.deleteByAssignmentIdAndExtractionSource(assignmentId, ExtractionSource.RULE_ENGINE);
        requirementRepository.saveAll(extracted);

        assignment.setStatus(AssignmentStatus.REQUIREMENTS_REVIEW);
        assignment.setRequirementsConfirmed(false);
        assignmentRepository.save(assignment);

        return list(assignmentId, userId);
    }

    @Transactional(readOnly = true)
    public List<RequirementItemDto> list(UUID assignmentId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        return requirementRepository.findByAssignmentIdOrderByDisplayOrderAscCreatedAtAsc(assignmentId)
                .stream()
                .map(RequirementItemDto::from)
                .toList();
    }

    @Transactional
    public RequirementItemDto create(UUID assignmentId, UUID userId, CreateRequirementRequest request) {
        Assignment assignment = assignmentService.requireOwnedAssignment(assignmentId, userId);
        int order = (int) requirementRepository.countByAssignmentId(assignmentId);
        RequirementItem item = new RequirementItem(
                UUID.randomUUID(),
                assignmentId,
                null,
                request.category(),
                request.title().trim(),
                request.description().trim(),
                null,
                null,
                request.expectedValue() != null && !request.expectedValue().isBlank() ? request.expectedValue().trim() : null,
                request.mandatory() == null || request.mandatory(),
                ExtractionSource.USER_MANUAL,
                order
        );
        item.setUserVerified(true);
        requirementRepository.save(item);
        assignment.touch();
        assignmentRepository.save(assignment);
        return RequirementItemDto.from(item);
    }

    @Transactional
    public RequirementItemDto update(UUID assignmentId, UUID requirementId, UUID userId, UpdateRequirementRequest request) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        RequirementItem item = requirementRepository.findById(requirementId)
                .filter(r -> r.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Requirement item not found."));

        if (request.category() != null) item.setCategory(request.category());
        if (request.title() != null && !request.title().isBlank()) item.setTitle(request.title().trim());
        if (request.description() != null && !request.description().isBlank()) item.setDescription(request.description().trim());
        if (request.expectedValue() != null) item.setExpectedValue(request.expectedValue().isBlank() ? null : request.expectedValue().trim());
        if (request.mandatory() != null) item.setMandatory(request.mandatory());
        if (request.userVerified() != null) item.setUserVerified(request.userVerified());

        return RequirementItemDto.from(requirementRepository.save(item));
    }

    @Transactional
    public void delete(UUID assignmentId, UUID requirementId, UUID userId) {
        assignmentService.requireOwnedAssignment(assignmentId, userId);
        RequirementItem item = requirementRepository.findById(requirementId)
                .filter(r -> r.getAssignmentId().equals(assignmentId))
                .orElseThrow(() -> new ResourceNotFoundException("Requirement item not found."));
        requirementRepository.delete(item);
    }

    @Transactional
    public List<RequirementItemDto> confirmAll(UUID assignmentId, UUID userId) {
        Assignment assignment = assignmentService.requireOwnedAssignment(assignmentId, userId);
        List<RequirementItem> items = requirementRepository.findByAssignmentIdOrderByDisplayOrderAscCreatedAtAsc(assignmentId);
        if (items.isEmpty()) {
            throw new BadRequestException("NO_REQUIREMENTS",
                    "Add or extract at least one requirement before confirming.");
        }
        for (RequirementItem item : items) {
            item.setUserVerified(true);
        }
        requirementRepository.saveAll(items);
        assignment.setRequirementsConfirmed(true);
        assignment.setStatus(AssignmentStatus.READY_FOR_ANALYSIS);
        assignmentRepository.save(assignment);
        return items.stream().map(RequirementItemDto::from).toList();
    }
}
