package com.submitcheck.presentations;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.documents.DocumentSection;
import com.submitcheck.groups.GroupMember;
import com.submitcheck.groups.GroupRole;
import com.submitcheck.requirements.ExtractionSource;
import com.submitcheck.requirements.RequirementCategory;
import com.submitcheck.requirements.RequirementItem;
import com.submitcheck.tasks.GroupTask;
import com.submitcheck.tasks.TaskDistributionEngine;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TaskDistributionAndPresentationEngineTest {

    private final TaskDistributionEngine taskEngine = new TaskDistributionEngine();
    private final PresentationGeneratorEngine presentationEngine = new PresentationGeneratorEngine(new ObjectMapper());

    @Test
    void proposesBalancedTasksRespectingFocusAndRequiresApproval() {
        UUID groupId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        UUID assignId = UUID.randomUUID();

        GroupMember alice = new GroupMember(UUID.randomUUID(), groupId, null, "Student A", "a@uni.edu", GroupRole.OWNER, "Introduction and Problem Statement", 8);
        GroupMember bob = new GroupMember(UUID.randomUUID(), groupId, null, "Student B", "b@uni.edu", GroupRole.MEMBER, "Methodology and System Design", 8);
        GroupMember carol = new GroupMember(UUID.randomUUID(), groupId, null, "Student C", "c@uni.edu", GroupRole.MEMBER, "Testing and Results", 8);

        List<RequirementItem> reqs = List.of(
                req(assignId, RequirementCategory.REQUIRED_SECTION, "Required Section: Introduction", "Write Introduction and Problem Statement"),
                req(assignId, RequirementCategory.REQUIRED_SECTION, "Required Section: Methodology", "Explain Methodology and System Design"),
                req(assignId, RequirementCategory.REQUIRED_SECTION, "Required Section: Results", "Document Testing and Evaluation Results")
        );

        List<GroupTask> proposed = taskEngine.proposeTasks(
                groupId, actor, List.of(alice, bob, carol), reqs, Instant.now().plus(10, ChronoUnit.DAYS)
        );

        assertThat(proposed).hasSize(3);
        assertThat(proposed).allMatch(t -> !t.isApproved());
        assertThat(proposed.get(0).getAssigneeMemberId()).isEqualTo(alice.getId());
        assertThat(proposed.get(1).getAssigneeMemberId()).isEqualTo(bob.getId());
        assertThat(proposed.get(2).getAssigneeMemberId()).isEqualTo(carol.getId());
    }

    @Test
    void generatesDocumentGroundedPresentationSegmentsMatchingExactDuration() {
        UUID groupId = UUID.randomUUID();
        UUID planId = UUID.randomUUID();
        UUID docId = UUID.randomUUID();

        GroupMember a = new GroupMember(UUID.randomUUID(), groupId, null, "Student A", "a@uni.edu", GroupRole.OWNER, null, 6);
        GroupMember b = new GroupMember(UUID.randomUUID(), groupId, null, "Student B", "b@uni.edu", GroupRole.MEMBER, null, 6);
        GroupMember c = new GroupMember(UUID.randomUUID(), groupId, null, "Student C", "c@uni.edu", GroupRole.MEMBER, null, 6);

        List<DocumentSection> sections = List.of(
                new DocumentSection(UUID.randomUUID(), docId, 0, "1. Introduction", 1, 1, 0, 2, 180,
                        "Our project investigates campus energy optimization using smart meter telemetry. We target a 15 percent peak reduction."),
                new DocumentSection(UUID.randomUUID(), docId, 1, "2. System Architecture", 1, 2, 3, 5, 320,
                        "The architecture pairs an MQTT ingestion broker with a PostgreSQL time-series store. A scheduling worker shifts HVAC loads."),
                new DocumentSection(UUID.randomUUID(), docId, 2, "3. Results & Conclusion", 1, 4, 6, 8, 220,
                        "Field trials across three lecture halls recorded a 12.4 percent drop in peak kW usage. Future work extends coverage to dormitories."),
                new DocumentSection(UUID.randomUUID(), docId, 3, "References", 1, 5, 9, 10, 40,
                        "Smith (2024). Smart Grid Scheduling.")
        );

        var generated = presentationEngine.generate(planId, List.of(a, b, c), sections, 12);

        assertThat(generated.segments()).hasSize(3);
        // References section should be excluded from spoken segments
        assertThat(generated.segments()).noneMatch(s -> s.getSectionTitle().toLowerCase().contains("reference"));
        // Speaking notes grounded in actual document text
        assertThat(generated.segments().get(0).getSpeakingNotes()).contains("campus energy optimization");
        assertThat(generated.segments().get(1).getSpeakingNotes()).contains("MQTT ingestion broker");
        assertThat(generated.segments().get(2).getSpeakingNotes()).contains("12.4 percent drop");
        // Total allocated speaking time equals 12 minutes (720s)
        int totalSec = generated.segments().stream().mapToInt(PresentationSegment::getAllocatedSeconds).sum();
        assertThat(totalSec).isEqualTo(720);
        // Transitions populated
        assertThat(generated.segments().get(0).getTransitionCue()).contains("Student B");
    }

    private RequirementItem req(UUID assignId, RequirementCategory cat, String title, String desc) {
        return new RequirementItem(UUID.randomUUID(), assignId, null, cat, title, desc, null, 1, null, true, ExtractionSource.RULE_ENGINE, 0);
    }
}
