package com.submitcheck.presentations;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.documents.DocumentSection;
import com.submitcheck.groups.GroupMember;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Generates balanced presentation speaker allocations grounded strictly in the
 * actual parsed sections of the uploaded submission document.
 * Never fabricates project findings, metrics, or technical details.
 */
@Service
public class PresentationGeneratorEngine {

    private final ObjectMapper objectMapper;

    public PresentationGeneratorEngine(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public GeneratedPresentation generate(
            UUID planId,
            List<GroupMember> members,
            List<DocumentSection> submissionSections,
            int totalDurationMinutes
    ) {
        int clampedMinutes = Math.max(3, Math.min(90, totalDurationMinutes));
        int totalSeconds = clampedMinutes * 60;

        // Exclude References/Bibliography from spoken presentation segments unless nothing else exists
        List<DocumentSection> speakableSections = submissionSections.stream()
                .filter(s -> !isBibliographySection(s.getHeading()))
                .toList();
        if (speakableSections.isEmpty()) {
            speakableSections = submissionSections;
        }

        List<PresentationSegment> segments = new ArrayList<>();
        if (!speakableSections.isEmpty()) {
            segments = buildDocumentGroundedSegments(planId, members, speakableSections, totalSeconds);
        } else {
            segments = buildOutlineOnlySegments(planId, members, totalSeconds);
        }

        List<String> checklist = List.of(
                "Confirm each speaker rehearses within their allocated time using the Rehearsal Timer",
                "Verify every technical claim and chart on slides matches the submitted report",
                "Practice smooth handoff cues between consecutive speakers",
                "Test slide deck / media playback on the presentation room display before class",
                "Prepare 2–3 concise answers for likely Q&A questions on methodology and limitations"
        );

        return new GeneratedPresentation(segments, toJson(checklist));
    }

    private List<PresentationSegment> buildDocumentGroundedSegments(
            UUID planId,
            List<GroupMember> members,
            List<DocumentSection> sections,
            int totalSeconds
    ) {
        int speakerCount = members.size();
        // Partition sections sequentially across speakers so narrative flow stays logical
        List<List<DocumentSection>> buckets = new ArrayList<>();
        for (int i = 0; i < speakerCount; i++) {
            buckets.add(new ArrayList<>());
        }

        if (sections.size() <= speakerCount) {
            for (int i = 0; i < sections.size(); i++) {
                buckets.get(i).add(sections.get(i));
            }
        } else {
            int totalWords = sections.stream().mapToInt(s -> Math.max(40, s.getWordCount())).sum();
            double targetPerSpeaker = (double) totalWords / speakerCount;
            int bucketIdx = 0;
            int runningWords = 0;

            for (int i = 0; i < sections.size(); i++) {
                DocumentSection sec = sections.get(i);
                int remainingSections = sections.size() - i;
                int remainingBuckets = speakerCount - bucketIdx;

                if (bucketIdx < speakerCount - 1
                        && !buckets.get(bucketIdx).isEmpty()
                        && (runningWords >= targetPerSpeaker || remainingSections == remainingBuckets)) {
                    bucketIdx++;
                    runningWords = 0;
                }
                buckets.get(bucketIdx).add(sec);
                runningWords += Math.max(40, sec.getWordCount());
            }
        }

        // Remove empty buckets (e.g., if more members than sections, assign Q&A/Overview roles cleanly)
        List<BucketWithWeight> activeBuckets = new ArrayList<>();
        for (int i = 0; i < speakerCount; i++) {
            GroupMember member = members.get(i);
            List<DocumentSection> secList = buckets.get(i);
            int weight = secList.isEmpty()
                    ? 60
                    : secList.stream().mapToInt(s -> Math.max(50, s.getWordCount())).sum();
            activeBuckets.add(new BucketWithWeight(member, secList, weight));
        }

        int totalWeight = activeBuckets.stream().mapToInt(BucketWithWeight::weight).sum();
        int allocatedSoFar = 0;
        List<PresentationSegment> result = new ArrayList<>();

        for (int i = 0; i < activeBuckets.size(); i++) {
            BucketWithWeight b = activeBuckets.get(i);
            int seconds;
            if (i == activeBuckets.size() - 1) {
                seconds = Math.max(30, totalSeconds - allocatedSoFar);
            } else {
                int raw = (int) Math.round(((double) b.weight() / totalWeight) * totalSeconds);
                seconds = Math.max(30, (raw / 15) * 15);
                allocatedSoFar += seconds;
            }

            String sectionTitle;
            List<String> topics;
            String notes;
            String sourceHeading = null;
            Integer sourcePage = null;

            if (b.sections().isEmpty()) {
                sectionTitle = "Q&A Moderation & Synthesis";
                topics = List.of("Audience Q&A facilitation", "Key takeaway recap grounded in the report");
                notes = "No additional document section remained after splitting; coordinate Q&A and summarize key points directly from the uploaded report without adding unverified claims.";
            } else {
                topics = b.sections().stream().map(DocumentSection::getHeading).toList();
                sectionTitle = topics.size() == 1
                        ? topics.get(0)
                        : topics.get(0) + " & " + topics.get(topics.size() - 1);
                sourceHeading = b.sections().get(0).getHeading();
                sourcePage = b.sections().get(0).getPageNumber();
                notes = buildGroundedSpeakingNotes(b.sections());
            }

            String transition;
            if (i < activeBuckets.size() - 1) {
                BucketWithWeight next = activeBuckets.get(i + 1);
                String nextTitle = next.sections().isEmpty()
                        ? "Q&A and closing synthesis"
                        : next.sections().get(0).getHeading();
                transition = "Transition to " + next.member().getMemberName()
                        + ": \"With " + sectionTitle + " covered, " + next.member().getMemberName()
                        + " will now walk through " + nextTitle + ".\"";
            } else {
                transition = "Closing cue: Summarize the main documented takeaways and invite questions from the lecturer and audience.";
            }

            result.add(new PresentationSegment(
                    UUID.randomUUID(),
                    planId,
                    i,
                    b.member().getId(),
                    b.member().getMemberName(),
                    truncate(sectionTitle, 250),
                    toJson(topics),
                    notes,
                    transition,
                    seconds,
                    sourceHeading,
                    sourcePage
            ));
        }

        return result;
    }

    private List<PresentationSegment> buildOutlineOnlySegments(
            UUID planId,
            List<GroupMember> members,
            int totalSeconds
    ) {
        String[][] defaults = {
                {"Introduction & Problem Overview", "Project overview, Problem statement, Objectives"},
                {"Technical Methodology & Design", "Architecture, Methodology, Implementation"},
                {"Evaluation, Results & Conclusion", "Testing, Findings, Conclusion"}
        };

        int count = members.size();
        int perMember = Math.max(60, (totalSeconds / count / 15) * 15);
        List<PresentationSegment> segments = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            GroupMember m = members.get(i);
            String[] template = defaults[i % defaults.length];
            int seconds = (i == count - 1) ? Math.max(60, totalSeconds - perMember * (count - 1)) : perMember;
            String transition = (i < count - 1)
                    ? "Transition to " + members.get(i + 1).getMemberName() + " for the next section."
                    : "Closing cue: Thank the audience and open the floor for Q&A.";

            segments.add(new PresentationSegment(
                    UUID.randomUUID(),
                    planId,
                    i,
                    m.getId(),
                    m.getMemberName(),
                    template[0],
                    toJson(Arrays.stream(template[1].split(",")).map(String::trim).toList()),
                    "No uploaded submission document was linked to this group yet. Upload File B (your completed report) and regenerate to populate verbatim document-grounded speaking notes.",
                    transition,
                    seconds,
                    null,
                    null
            ));
        }
        return segments;
    }

    private String buildGroundedSpeakingNotes(List<DocumentSection> sections) {
        StringBuilder notes = new StringBuilder();
        for (DocumentSection sec : sections) {
            notes.append("• ").append(sec.getHeading());
            if (sec.getPageNumber() != null) {
                notes.append(" (Page/Slide ").append(sec.getPageNumber()).append(")");
            }
            notes.append(": ");
            String extractedSentences = extractFirstTwoSentences(sec.getContentText());
            notes.append(extractedSentences.isBlank()
                    ? "(Section contains minimal text; expand before presenting.)"
                    : extractedSentences);
            notes.append("\n");
        }
        return notes.toString().trim();
    }

    private String extractFirstTwoSentences(String text) {
        if (text == null || text.isBlank()) return "";
        String normalized = text.replaceAll("\\s+", " ").trim();
        String[] sentences = normalized.split("(?<=[.!?])\\s+");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(2, sentences.length); i++) {
            if (out.length() > 0) out.append(" ");
            out.append(sentences[i]);
            if (out.length() >= 320) break;
        }
        String s = out.toString().trim();
        return s.length() <= 360 ? s : s.substring(0, 359) + "…";
    }

    private boolean isBibliographySection(String heading) {
        if (heading == null) return false;
        String lower = heading.toLowerCase(Locale.ROOT);
        return lower.contains("reference") || lower.contains("bibliography") || lower.contains("works cited");
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    public record GeneratedPresentation(List<PresentationSegment> segments, String practiceChecklistJson) {}
    private record BucketWithWeight(GroupMember member, List<DocumentSection> sections, int weight) {}
}
