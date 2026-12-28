package com.submitcheck.analysis;

import com.submitcheck.assignments.Assignment;
import com.submitcheck.assignments.AssignmentRepository;
import com.submitcheck.assignments.AssignmentService;
import com.submitcheck.assignments.AssignmentStatus;
import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.common.exceptions.ForbiddenException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.documents.*;
import com.submitcheck.requirements.RequirementItem;
import com.submitcheck.requirements.RequirementItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AnalysisService {

    private final AssignmentService assignmentService;
    private final AssignmentRepository assignmentRepository;
    private final DocumentRepository documentRepository;
    private final DocumentSectionRepository sectionRepository;
    private final RequirementItemRepository requirementRepository;
    private final AnalysisRunRepository analysisRunRepository;
    private final RequirementFindingRepository findingRepository;
    private final RequirementComparisonEngine comparisonEngine;

    public AnalysisService(
            AssignmentService assignmentService,
            AssignmentRepository assignmentRepository,
            DocumentRepository documentRepository,
            DocumentSectionRepository sectionRepository,
            RequirementItemRepository requirementRepository,
            AnalysisRunRepository analysisRunRepository,
            RequirementFindingRepository findingRepository,
            RequirementComparisonEngine comparisonEngine
    ) {
        this.assignmentService = assignmentService;
        this.assignmentRepository = assignmentRepository;
        this.documentRepository = documentRepository;
        this.sectionRepository = sectionRepository;
        this.requirementRepository = requirementRepository;
        this.analysisRunRepository = analysisRunRepository;
        this.findingRepository = findingRepository;
        this.comparisonEngine = comparisonEngine;
    }

    @Transactional
    public AnalysisDtos.AnalysisDetailDto runAnalysis(UUID assignmentId, UUID userId, UUID requestedSubmissionDocId) {
        Assignment assignment = assignmentService.requireOwnedAssignment(assignmentId, userId);

        List<RequirementItem> requirements = requirementRepository
                .findByAssignmentIdOrderByDisplayOrderAscCreatedAtAsc(assignmentId);
        if (requirements.isEmpty()) {
            throw new BadRequestException("NO_REQUIREMENTS",
                    "Extract or add assignment requirements before running an analysis.");
        }

        Document submission;
        if (requestedSubmissionDocId != null) {
            submission = documentRepository.findById(requestedSubmissionDocId)
                    .filter(d -> d.getAssignmentId().equals(assignmentId) && d.getDocumentRole() == DocumentRole.SUBMISSION)
                    .orElseThrow(() -> new ResourceNotFoundException("Submission document not found."));
        } else {
            submission = documentRepository
                    .findFirstByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(assignmentId, DocumentRole.SUBMISSION)
                    .orElseThrow(() -> new BadRequestException("MISSING_SUBMISSION_DOCUMENT",
                            "Upload File B (your completed assignment) before running an analysis."));
        }

        if (submission.getParseStatus() != ParseStatus.PARSED) {
            throw new BadRequestException("SUBMISSION_NOT_PARSED",
                    "Submission document could not be parsed cleanly. Please re-upload a readable file.");
        }

        UUID reqDocId = documentRepository
                .findFirstByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(assignmentId, DocumentRole.REQUIREMENT)
                .map(Document::getId)
                .orElse(null);

        List<DocumentSection> sections = sectionRepository.findByDocumentIdOrderBySectionOrderAsc(submission.getId());

        UUID runId = UUID.randomUUID();
        AnalysisRun run = new AnalysisRun(
                runId,
                assignmentId,
                reqDocId,
                submission.getId(),
                userId,
                RequirementComparisonEngine.ENGINE_VERSION,
                RequirementComparisonEngine.ACADEMIC_DISCLAIMER
        );
        analysisRunRepository.save(run);

        List<RequirementFinding> findings = comparisonEngine.evaluate(runId, requirements, submission, sections);
        findingRepository.saveAll(findings);

        int met = 0, partial = 0, notMet = 0, manual = 0, unable = 0;
        for (RequirementFinding f : findings) {
            switch (f.getStatus()) {
                case MET -> met++;
                case PARTIALLY_MET -> partial++;
                case NOT_MET -> notMet++;
                case NEEDS_MANUAL_REVIEW -> manual++;
                case UNABLE_TO_DETERMINE -> unable++;
            }
        }

        String summary = String.format(
                "Your assignment has %d met requirement(s), %d partially met, %d not met, %d item(s) requiring manual review, and %d unable to determine.",
                met, partial, notMet, manual, unable
        );
        run.complete(met, partial, notMet, manual, unable, summary);
        analysisRunRepository.save(run);

        assignment.setStatus(AssignmentStatus.ANALYZED);
        assignment.touch();
        assignmentRepository.save(assignment);

        return new AnalysisDtos.AnalysisDetailDto(
                AnalysisDtos.AnalysisSummaryDto.from(run, assignment.getTitle(), submission.getOriginalFilename()),
                DocumentDto.from(submission),
                sections.stream().map(DocumentSectionDto::from).toList(),
                findings.stream().map(AnalysisDtos.FindingDto::from).toList()
        );
    }

    @Transactional(readOnly = true)
    public List<AnalysisDtos.AnalysisSummaryDto> listForAssignment(UUID assignmentId, UUID userId) {
        Assignment assignment = assignmentService.requireOwnedAssignment(assignmentId, userId);
        List<AnalysisRun> runs = analysisRunRepository.findByAssignmentIdOrderByStartedAtDesc(assignmentId);
        return toSummaryList(runs, Map.of(assignment.getId(), assignment.getTitle()));
    }

    @Transactional(readOnly = true)
    public List<AnalysisDtos.AnalysisSummaryDto> listForUser(UUID userId) {
        List<AnalysisRun> runs = analysisRunRepository.findByTriggeredByOrderByStartedAtDesc(userId);
        Map<UUID, String> assignmentTitles = new HashMap<>();
        assignmentRepository.findByOwnerIdOrderByUpdatedAtDesc(userId)
                .forEach(a -> assignmentTitles.put(a.getId(), a.getTitle()));
        return toSummaryList(runs, assignmentTitles);
    }

    @Transactional(readOnly = true)
    public AnalysisDtos.AnalysisDetailDto getDetail(UUID analysisId, UUID userId) {
        AnalysisRun run = analysisRunRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("Analysis run not found."));
        Assignment assignment = assignmentRepository.findById(run.getAssignmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found."));
        if (!assignment.getOwnerId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to view this analysis.");
        }

        Document submission = documentRepository.findById(run.getSubmissionDocumentId())
                .orElseThrow(() -> new ResourceNotFoundException("Submission document no longer exists."));
        List<DocumentSection> sections = sectionRepository.findByDocumentIdOrderBySectionOrderAsc(submission.getId());
        List<RequirementFinding> findings = findingRepository.findByAnalysisRunId(run.getId());

        return new AnalysisDtos.AnalysisDetailDto(
                AnalysisDtos.AnalysisSummaryDto.from(run, assignment.getTitle(), submission.getOriginalFilename()),
                DocumentDto.from(submission),
                sections.stream().map(DocumentSectionDto::from).toList(),
                findings.stream().map(AnalysisDtos.FindingDto::from).toList()
        );
    }

    private List<AnalysisDtos.AnalysisSummaryDto> toSummaryList(List<AnalysisRun> runs, Map<UUID, String> titles) {
        Map<UUID, String> docNames = new HashMap<>();
        Set<UUID> docIds = new HashSet<>();
        runs.forEach(r -> docIds.add(r.getSubmissionDocumentId()));
        documentRepository.findAllById(docIds).forEach(d -> docNames.put(d.getId(), d.getOriginalFilename()));

        return runs.stream()
                .map(r -> AnalysisDtos.AnalysisSummaryDto.from(
                        r,
                        titles.getOrDefault(r.getAssignmentId(), "Assignment"),
                        docNames.getOrDefault(r.getSubmissionDocumentId(), "Submission")
                ))
                .toList();
    }
}
