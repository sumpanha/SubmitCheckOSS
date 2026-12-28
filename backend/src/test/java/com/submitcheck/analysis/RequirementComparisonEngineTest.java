package com.submitcheck.analysis;

import com.submitcheck.documents.Document;
import com.submitcheck.documents.DocumentRole;
import com.submitcheck.documents.DocumentSection;
import com.submitcheck.documents.FileFormat;
import com.submitcheck.requirements.ExtractionSource;
import com.submitcheck.requirements.RequirementCategory;
import com.submitcheck.requirements.RequirementItem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RequirementComparisonEngineTest {

    private final RequirementComparisonEngine engine = new RequirementComparisonEngine();

    @Test
    void distinguishesSubstantiveSectionsFromStubHeadingsAndNeverFalselyMarksSubjectiveRubricMet() {
        UUID assignmentId = UUID.randomUUID();
        UUID docId = UUID.randomUUID();
        UUID runId = UUID.randomUUID();

        Document submission = new Document(
                docId, assignmentId, UUID.randomUUID(), DocumentRole.SUBMISSION,
                "My_Final_Report.docx", "k1", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                FileFormat.DOCX, 2000, "abc", 1
        );
        submission.setWordCount(1800);
        submission.setPageCount(5);
        submission.setFigureCount(1);
        submission.setTableCount(1);
        submission.setReferenceCount(4);
        submission.setDetectedCitationStyle("APA_7");

        String substantiveIntro = "This software engineering project investigates automated requirement verification for university assignments. "
                + "Students frequently overlook structural sections, reference minimums, and formatting constraints when preparing complex reports under deadline pressure. "
                + "Our system parses instructor briefs and compares them deterministically against student drafts to produce transparent, evidence-linked readiness feedback before final submission.";

        List<DocumentSection> sections = List.of(
                new DocumentSection(UUID.randomUUID(), docId, 0, "1. Introduction", 1, 1, 0, 2, 52, substantiveIntro),
                new DocumentSection(UUID.randomUUID(), docId, 1, "2. Methodology", 1, 2, 3, 3, 6, "We will describe our approach later."),
                new DocumentSection(UUID.randomUUID(), docId, 2, "3. Evaluation", 1, 3, 4, 6, 48,
                        "We evaluated critical reasoning, algorithmic scalability, and security boundaries across twenty benchmark documents. "
                                + "The empirical benchmark demonstrated consistent section detection and highlighted where human judgment remains essential for rubric quality and analytical rigor.")
        );

        RequirementItem reqIntro = req(assignmentId, RequirementCategory.REQUIRED_SECTION, "Required Section: Introduction", "Must include Introduction", "Introduction");
        RequirementItem reqMethod = req(assignmentId, RequirementCategory.REQUIRED_SECTION, "Required Section: Methodology", "Must include Methodology", "Methodology");
        RequirementItem reqConclusion = req(assignmentId, RequirementCategory.REQUIRED_SECTION, "Required Section: Conclusion", "Must include Conclusion", "Conclusion");
        RequirementItem reqWords = req(assignmentId, RequirementCategory.WORD_COUNT, "Word Count Range", "1500 to 2500 words", "min:1500,max:2500");
        RequirementItem reqRubric = req(assignmentId, RequirementCategory.RUBRIC_CRITERION, "Rubric: Critical reasoning and scalability (25%)", "Demonstrate critical reasoning and algorithmic scalability (25%)", "weight:25");

        List<RequirementFinding> findings = engine.evaluate(
                runId,
                List.of(reqIntro, reqMethod, reqConclusion, reqWords, reqRubric),
                submission,
                sections
        );

        assertThat(findings).hasSize(5);
        assertThat(findings.get(0).getStatus()).isEqualTo(FindingStatus.MET);
        assertThat(findings.get(0).getEvidencePage()).isEqualTo(1);
        assertThat(findings.get(0).getEvidenceHeading()).isEqualTo("1. Introduction");

        // Heading with only 6 words must NOT be marked MET
        assertThat(findings.get(1).getStatus()).isEqualTo(FindingStatus.PARTIALLY_MET);
        assertThat(findings.get(1).getExplanation()).contains("6 words");

        // Missing section -> NOT_MET
        assertThat(findings.get(2).getStatus()).isEqualTo(FindingStatus.NOT_MET);

        // Word count 1800 in [1500, 2500] -> MET
        assertThat(findings.get(3).getStatus()).isEqualTo(FindingStatus.MET);

        // Subjective rubric criterion with matching keywords -> NEEDS_MANUAL_REVIEW (never falsely MET)
        assertThat(findings.get(4).getStatus()).isEqualTo(FindingStatus.NEEDS_MANUAL_REVIEW);
        assertThat(findings.get(4).getEvidenceHeading()).isEqualTo("3. Evaluation");
    }

    @Test
    void returnsUnableToDetermineForMp4MediaSubmissions() {
        UUID assignmentId = UUID.randomUUID();
        Document mp4 = new Document(
                UUID.randomUUID(), assignmentId, UUID.randomUUID(), DocumentRole.SUBMISSION,
                "demo.mp4", "k2", "video/mp4", FileFormat.MP4, 50000, "def", 1
        );
        mp4.setWordCount(0);
        mp4.setPageCount(1);

        RequirementItem reqIntro = req(assignmentId, RequirementCategory.REQUIRED_SECTION, "Required Section: Introduction", "Include Introduction", "Introduction");
        List<RequirementFinding> findings = engine.evaluate(UUID.randomUUID(), List.of(reqIntro), mp4, List.of());

        assertThat(findings).hasSize(1);
        assertThat(findings.get(0).getStatus()).isEqualTo(FindingStatus.UNABLE_TO_DETERMINE);
    }

    private RequirementItem req(UUID assignmentId, RequirementCategory cat, String title, String desc, String expected) {
        return new RequirementItem(
                UUID.randomUUID(), assignmentId, null, cat, title, desc, null, 1, expected,
                true, ExtractionSource.RULE_ENGINE, 0
        );
    }
}
