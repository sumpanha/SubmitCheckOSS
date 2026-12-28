package com.submitcheck.tasks;

import com.submitcheck.groups.GroupMember;
import com.submitcheck.requirements.RequirementCategory;
import com.submitcheck.requirements.RequirementItem;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Deterministic fair task distribution engine.
 * Proposes balanced responsibilities across group members based on assignment
 * requirements, estimated effort, member preferred focus, and weekly availability.
 * Proposed tasks start with approved=false so every member can edit and approve them.
 */
@Service
public class TaskDistributionEngine {

    public List<GroupTask> proposeTasks(
            UUID groupId,
            UUID actorUserId,
            List<GroupMember> members,
            List<RequirementItem> requirements,
            Instant groupDueDate
    ) {
        if (members.isEmpty()) {
            return List.of();
        }

        List<CandidateTask> candidates = buildCandidates(requirements);
        Map<UUID, Double> assignedLoadRatio = new HashMap<>();
        for (GroupMember m : members) {
            assignedLoadRatio.put(m.getId(), 0.0);
        }

        List<GroupTask> proposed = new ArrayList<>();
        int order = 0;

        for (CandidateTask c : candidates) {
            GroupMember bestMember = selectBestMember(c, members, assignedLoadRatio);
            double avail = Math.max(1.0, bestMember.getAvailabilityHours());
            assignedLoadRatio.put(
                    bestMember.getId(),
                    assignedLoadRatio.get(bestMember.getId()) + (c.estimatedHours() / avail)
            );

            Instant taskDue = computeStaggeredDueDate(groupDueDate, c.priority());

            proposed.add(new GroupTask(
                    UUID.randomUUID(),
                    groupId,
                    c.title(),
                    c.description(),
                    c.priority(),
                    c.estimatedHours(),
                    bestMember.getId(),
                    taskDue,
                    c.sourceRequirementId(),
                    false, // Requires team review & approval
                    order++,
                    actorUserId
            ));
        }

        return proposed;
    }

    private GroupMember selectBestMember(
            CandidateTask candidate,
            List<GroupMember> members,
            Map<UUID, Double> loadRatioByMember
    ) {
        String candidateText = (candidate.title() + " " + candidate.description()).toLowerCase(Locale.ROOT);
        GroupMember best = members.get(0);
        double bestScore = Double.NEGATIVE_INFINITY;

        for (GroupMember m : members) {
            double loadPenalty = loadRatioByMember.getOrDefault(m.getId(), 0.0) * 3.0;
            double focusBonus = computeFocusAffinity(candidateText, m.getPreferredFocus());
            double score = focusBonus - loadPenalty;
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
        }
        return best;
    }

    private double computeFocusAffinity(String taskText, String preferredFocus) {
        if (preferredFocus == null || preferredFocus.isBlank()) return 0.0;
        double bonus = 0.0;
        for (String token : preferredFocus.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (token.length() >= 4 && taskText.contains(token)) {
                bonus += 1.75;
            }
        }
        return Math.min(bonus, 3.5);
    }

    private List<CandidateTask> buildCandidates(List<RequirementItem> requirements) {
        List<CandidateTask> list = new ArrayList<>();
        if (requirements != null && !requirements.isEmpty()) {
            for (RequirementItem req : requirements) {
                if (req.getCategory() == RequirementCategory.DEADLINE) continue;
                list.add(new CandidateTask(
                        buildTaskTitle(req),
                        req.getDescription(),
                        estimatePriority(req.getCategory(), req.isMandatory()),
                        estimateEffortHours(req.getCategory()),
                        req.getId()
                ));
            }
        }

        if (list.isEmpty()) {
            // Sensible academic defaults when no requirements are linked yet
            list.add(new CandidateTask("Introduction & Problem Statement",
                    "Draft project background, problem statement, and objectives.", TaskPriority.HIGH, 3.0, null));
            list.add(new CandidateTask("Literature Review & References",
                    "Collect peer-reviewed sources and synthesize related work.", TaskPriority.MEDIUM, 3.5, null));
            list.add(new CandidateTask("Methodology & System Design",
                    "Document technical architecture, methodology, and diagrams.", TaskPriority.HIGH, 4.0, null));
            list.add(new CandidateTask("Testing & Evaluation Results",
                    "Execute tests, compile tables/figures, and analyze findings.", TaskPriority.HIGH, 3.5, null));
            list.add(new CandidateTask("Conclusion & Final Formatting Review",
                    "Write conclusion, check citations, and verify submission brief.", TaskPriority.MEDIUM, 2.5, null));
            list.add(new CandidateTask("Presentation Slides & Rehearsal Coordination",
                    "Prepare slide outline and align speaker transitions.", TaskPriority.MEDIUM, 2.0, null));
        }

        return list;
    }

    private String buildTaskTitle(RequirementItem req) {
        String raw = req.getTitle();
        if (req.getCategory() == RequirementCategory.REQUIRED_SECTION) {
            return "Write " + raw.replaceFirst("(?i)^Required Section:\\s*", "") + " Section";
        }
        return raw.length() <= 240 ? raw : raw.substring(0, 240);
    }

    private TaskPriority estimatePriority(RequirementCategory cat, boolean mandatory) {
        if (!mandatory) return TaskPriority.LOW;
        return switch (cat) {
            case REQUIRED_SECTION, RUBRIC_CRITERION, WORD_COUNT, SUBMISSION_INSTRUCTION -> TaskPriority.HIGH;
            case CITATION_STYLE, MIN_REFERENCES, DIAGRAM_OR_TABLE, PRESENTATION -> TaskPriority.MEDIUM;
            default -> TaskPriority.LOW;
        };
    }

    private double estimateEffortHours(RequirementCategory cat) {
        return switch (cat) {
            case REQUIRED_SECTION -> 3.0;
            case RUBRIC_CRITERION -> 2.5;
            case DIAGRAM_OR_TABLE -> 2.0;
            case MIN_REFERENCES, CITATION_STYLE -> 2.0;
            case PRESENTATION -> 2.5;
            case FORMATTING, WORD_COUNT, SUBMISSION_INSTRUCTION -> 1.0;
            default -> 1.5;
        };
    }

    private Instant computeStaggeredDueDate(Instant groupDueDate, TaskPriority priority) {
        if (groupDueDate == null) return null;
        int bufferDays = switch (priority) {
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
        };
        Instant candidate = groupDueDate.minus(bufferDays, ChronoUnit.DAYS);
        return candidate.isAfter(Instant.now()) ? candidate : groupDueDate;
    }

    private record CandidateTask(
            String title,
            String description,
            TaskPriority priority,
            double estimatedHours,
            UUID sourceRequirementId
    ) {}
}
