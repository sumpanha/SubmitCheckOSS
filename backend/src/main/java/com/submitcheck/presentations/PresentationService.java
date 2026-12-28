package com.submitcheck.presentations;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.common.exceptions.BadRequestException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import com.submitcheck.documents.*;
import com.submitcheck.groups.GroupMember;
import com.submitcheck.groups.GroupService;
import com.submitcheck.groups.ProjectGroup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class PresentationService {

    private final GroupService groupService;
    private final DocumentRepository documentRepository;
    private final DocumentSectionRepository sectionRepository;
    private final PresentationPlanRepository planRepository;
    private final PresentationSegmentRepository segmentRepository;
    private final PresentationGeneratorEngine generatorEngine;
    private final ObjectMapper objectMapper;

    public PresentationService(
            GroupService groupService,
            DocumentRepository documentRepository,
            DocumentSectionRepository sectionRepository,
            PresentationPlanRepository planRepository,
            PresentationSegmentRepository segmentRepository,
            PresentationGeneratorEngine generatorEngine,
            ObjectMapper objectMapper
    ) {
        this.groupService = groupService;
        this.documentRepository = documentRepository;
        this.sectionRepository = sectionRepository;
        this.planRepository = planRepository;
        this.segmentRepository = segmentRepository;
        this.generatorEngine = generatorEngine;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public PresentationDtos.PresentationPlanDto generate(
            UUID groupId,
            UUID userId,
            PresentationDtos.GeneratePresentationRequest req
    ) {
        ProjectGroup group = groupService.requireAccessibleGroup(groupId, userId);
        List<GroupMember> members = groupService.getMembers(groupId);
        if (members.isEmpty()) {
            throw new BadRequestException("NO_GROUP_MEMBERS", "Add at least one group member before generating a presentation plan.");
        }

        Document sourceDoc = resolveSourceSubmission(group, req != null ? req.submissionDocumentId() : null);
        List<DocumentSection> sections = sourceDoc != null
                ? sectionRepository.findByDocumentIdOrderBySectionOrderAsc(sourceDoc.getId())
                : List.of();

        int durationMinutes = (req != null && req.totalDurationMinutes() != null) ? req.totalDurationMinutes() : 12;
        String title = (req != null && req.title() != null && !req.title().isBlank())
                ? req.title().trim()
                : group.getName() + " — Presentation Plan";

        UUID planId = UUID.randomUUID();
        var generated = generatorEngine.generate(planId, members, sections, durationMinutes);

        PresentationPlan plan = new PresentationPlan(
                planId,
                groupId,
                group.getAssignmentId(),
                sourceDoc != null ? sourceDoc.getId() : null,
                title,
                durationMinutes,
                generated.practiceChecklistJson(),
                userId
        );
        planRepository.save(plan);
        segmentRepository.saveAll(generated.segments());

        return toDto(plan, generated.segments(), sourceDoc != null ? sourceDoc.getOriginalFilename() : null);
    }

    @Transactional(readOnly = true)
    public List<PresentationDtos.PresentationPlanDto> listForGroup(UUID groupId, UUID userId) {
        groupService.requireAccessibleGroup(groupId, userId);
        return planRepository.findByGroupIdOrderByCreatedAtDesc(groupId)
                .stream()
                .map(p -> toDto(p, segmentRepository.findByPlanIdOrderBySegmentOrderAsc(p.getId()), findDocName(p.getSourceDocumentId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public PresentationDtos.PresentationPlanDto getPlan(UUID planId, UUID userId) {
        PresentationPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Presentation plan not found."));
        groupService.requireAccessibleGroup(plan.getGroupId(), userId);
        List<PresentationSegment> segments = segmentRepository.findByPlanIdOrderBySegmentOrderAsc(planId);
        return toDto(plan, segments, findDocName(plan.getSourceDocumentId()));
    }

    @Transactional
    public PresentationDtos.PresentationPlanDto updateSegment(
            UUID planId,
            UUID segmentId,
            UUID userId,
            PresentationDtos.UpdateSegmentRequest req
    ) {
        PresentationPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Presentation plan not found."));
        groupService.requireAccessibleGroup(plan.getGroupId(), userId);

        PresentationSegment seg = segmentRepository.findById(segmentId)
                .filter(s -> s.getPlanId().equals(planId))
                .orElseThrow(() -> new ResourceNotFoundException("Presentation segment not found."));

        if (req.memberId() != null) {
            GroupMember member = groupService.getMembers(plan.getGroupId()).stream()
                    .filter(m -> m.getId().equals(req.memberId()))
                    .findFirst()
                    .orElseThrow(() -> new BadRequestException("INVALID_MEMBER", "Selected speaker does not belong to this group."));
            seg.setMemberId(member.getId());
            seg.setSpeakerName(member.getMemberName());
        }
        if (req.sectionTitle() != null && !req.sectionTitle().isBlank()) seg.setSectionTitle(req.sectionTitle().trim());
        if (req.allocatedSeconds() != null) seg.setAllocatedSeconds(req.allocatedSeconds());
        if (req.speakingNotes() != null && !req.speakingNotes().isBlank()) seg.setSpeakingNotes(req.speakingNotes().trim());
        if (req.transitionCue() != null) seg.setTransitionCue(req.transitionCue().trim());

        segmentRepository.save(seg);

        // Recalculate plan total duration in minutes
        List<PresentationSegment> allSegments = segmentRepository.findByPlanIdOrderBySegmentOrderAsc(planId);
        int totalSec = allSegments.stream().mapToInt(PresentationSegment::getAllocatedSeconds).sum();
        plan.setTotalDurationMinutes(Math.max(1, (int) Math.round(totalSec / 60.0)));
        plan.touch();
        planRepository.save(plan);

        return toDto(plan, allSegments, findDocName(plan.getSourceDocumentId()));
    }

    @Transactional(readOnly = true)
    public String renderExportMarkdown(UUID planId, UUID userId, UUID filterMemberId) {
        PresentationDtos.PresentationPlanDto plan = getPlan(planId, userId);
        List<PresentationDtos.SegmentDto> segments = filterMemberId != null
                ? plan.segments().stream().filter(s -> filterMemberId.equals(s.memberId())).toList()
                : plan.segments();

        StringBuilder md = new StringBuilder();
        md.append("# ").append(plan.title()).append("\n\n");
        md.append("- **Total Target Duration:** ").append(plan.totalDurationMinutes()).append(" minutes\n");
        if (plan.sourceDocumentFilename() != null) {
            md.append("- **Grounded Source Document:** `").append(plan.sourceDocumentFilename()).append("`\n");
        }
        md.append("\n## Speaker Schedule & Document-Grounded Notes\n\n");

        for (var s : segments) {
            md.append("### ").append(s.speakerName()).append(" — ").append(s.sectionTitle())
                    .append(" (").append(formatDuration(s.allocatedSeconds())).append(")\n\n");
            if (!s.topics().isEmpty()) {
                md.append("**Topics:** ").append(String.join(", ", s.topics())).append("\n\n");
            }
            if (s.sourceSectionHeading() != null) {
                md.append("**Source Reference:** Section \"").append(s.sourceSectionHeading()).append("\"");
                if (s.sourcePage() != null) md.append(" (Page/Slide ").append(s.sourcePage()).append(")");
                md.append("\n\n");
            }
            md.append("**Speaking Notes:**\n").append(s.speakingNotes()).append("\n\n");
            if (s.transitionCue() != null && !s.transitionCue().isBlank()) {
                md.append("> **Speaker Transition:** ").append(s.transitionCue()).append("\n\n");
            }
        }

        md.append("## Practice Checklist\n\n");
        for (String item : plan.practiceChecklist()) {
            md.append("- [ ] ").append(item).append("\n");
        }
        return md.toString();
    }

    private Document resolveSourceSubmission(ProjectGroup group, UUID requestedDocId) {
        if (requestedDocId != null) {
            return documentRepository.findById(requestedDocId)
                    .filter(d -> d.getParseStatus() == ParseStatus.PARSED)
                    .orElse(null);
        }
        if (group.getAssignmentId() != null) {
            return documentRepository
                    .findFirstByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(group.getAssignmentId(), DocumentRole.SUBMISSION)
                    .filter(d -> d.getParseStatus() == ParseStatus.PARSED)
                    .orElse(null);
        }
        return null;
    }

    private String findDocName(UUID docId) {
        if (docId == null) return null;
        return documentRepository.findById(docId).map(Document::getOriginalFilename).orElse(null);
    }

    private PresentationDtos.PresentationPlanDto toDto(
            PresentationPlan plan,
            List<PresentationSegment> segments,
            String docFilename
    ) {
        return new PresentationDtos.PresentationPlanDto(
                plan.getId(),
                plan.getGroupId(),
                plan.getAssignmentId(),
                plan.getSourceDocumentId(),
                docFilename,
                plan.getTitle(),
                plan.getTotalDurationMinutes(),
                parseStringList(plan.getPracticeChecklistJson()),
                segments.stream().map(s -> new PresentationDtos.SegmentDto(
                        s.getId(),
                        s.getSegmentOrder(),
                        s.getMemberId(),
                        s.getSpeakerName(),
                        s.getSectionTitle(),
                        parseStringList(s.getTopicsJson()),
                        s.getSpeakingNotes(),
                        s.getTransitionCue(),
                        s.getAllocatedSeconds(),
                        s.getSourceSectionHeading(),
                        s.getSourcePage()
                )).toList(),
                plan.getCreatedAt(),
                plan.getUpdatedAt()
        );
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String formatDuration(int seconds) {
        int m = seconds / 60;
        int s = seconds % 60;
        return s == 0 ? m + " min" : String.format(Locale.ROOT, "%d min %02d sec", m, s);
    }
}
