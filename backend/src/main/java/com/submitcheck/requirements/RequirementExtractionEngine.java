package com.submitcheck.requirements;

import com.submitcheck.documents.Document;
import com.submitcheck.documents.DocumentSection;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic, provider-independent requirement extractor.
 * Extracts structured assignment requirements from File A (Assignment Requirements)
 * and prepares them for mandatory student review and confirmation.
 */
@Service
public class RequirementExtractionEngine {

    private static final Pattern WORD_RANGE = Pattern.compile(
            "(?i)(?:between\\s+)?(\\d{1,2},?\\d{3}|\\d{3,5})\\s*(?:to|-|–|and)\\s*(\\d{1,2},?\\d{3}|\\d{3,5})\\s*words"
    );
    private static final Pattern WORD_MIN = Pattern.compile(
            "(?i)(?:minimum(?:\\s+of)?|at\\s+least|no\\s+less\\s+than|min\\.?\\s*)\\s*(\\d{1,2},?\\d{3}|\\d{3,5})\\s*words"
    );
    private static final Pattern WORD_MAX = Pattern.compile(
            "(?i)(?:maximum(?:\\s+of)?|no\\s+more\\s+than|up\\s+to|word\\s+limit(?:\\s+of)?[:\\s]*)\\s*(\\d{1,2},?\\d{3}|\\d{3,5})\\s*words"
    );
    private static final Pattern MIN_REFS = Pattern.compile(
            "(?i)(?:at\\s+least|minimum(?:\\s+of)?|min\\.?|>=)\\s*(\\d{1,3})\\s*(?:academic\\s+|peer[- ]reviewed\\s+|scholarly\\s+)?(?:references|sources|citations)"
    );
    private static final Pattern FIGURE_OR_TABLE_COUNT = Pattern.compile(
            "(?i)(?:at\\s+least|minimum(?:\\s+of)?|include)\\s*(\\d{1,2})?\\s*(?:architecture\\s+|system\\s+|er\\s+|uml\\s+|comparison\\s+)?(diagrams?|figures?|tables?|charts?)"
    );
    private static final Pattern RUBRIC_WEIGHT = Pattern.compile(
            "(?i)(.+?)\\s*(?:\\(|[-–:]\\s*)(\\d{1,3})\\s*(?:%|marks?|points?)\\)?$"
    );
    private static final Pattern DEADLINE_PATTERN = Pattern.compile(
            "(?i)(?:deadline|due\\s+date|submit\\s+by|due\\s+on)[:\\s]+(.{6,80})"
    );
    private static final Pattern PRESENTATION_PATTERN = Pattern.compile(
            "(?i)(?:presentation|oral\\s+defense|demo).{0,80}?(\\d{1,2}\\s*(?:to|-|–)\\s*\\d{1,2}|\\d{1,2})\\s*(?:minutes?|mins?|slides?)"
    );

    private static final LinkedHashMap<String, String> TRACKED_SECTIONS = new LinkedHashMap<>();
    static {
        TRACKED_SECTIONS.put("abstract", "Abstract");
        TRACKED_SECTIONS.put("executive summary", "Executive Summary");
        TRACKED_SECTIONS.put("introduction", "Introduction");
        TRACKED_SECTIONS.put("problem statement", "Problem Statement");
        TRACKED_SECTIONS.put("literature review", "Literature Review");
        TRACKED_SECTIONS.put("methodology", "Methodology");
        TRACKED_SECTIONS.put("system design", "System Design");
        TRACKED_SECTIONS.put("architecture", "System Architecture");
        TRACKED_SECTIONS.put("implementation", "Implementation");
        TRACKED_SECTIONS.put("testing", "Testing");
        TRACKED_SECTIONS.put("evaluation", "Evaluation");
        TRACKED_SECTIONS.put("results", "Results");
        TRACKED_SECTIONS.put("discussion", "Discussion");
        TRACKED_SECTIONS.put("limitations", "Limitations");
        TRACKED_SECTIONS.put("conclusion", "Conclusion");
        TRACKED_SECTIONS.put("references", "References");
    }

    public List<RequirementItem> extract(UUID assignmentId, Document reqDocument, List<DocumentSection> sections) {
        String text = reqDocument.getExtractedText();
        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<RequirementItem> extracted = new ArrayList<>();
        Set<String> dedupeKeys = new HashSet<>();
        int order = 0;

        // Build line -> page lookup using parsed sections
        List<LineWithPage> lines = flattenLinesWithPages(text, sections);

        // 1. Word count limits
        for (LineWithPage lp : lines) {
            Matcher range = WORD_RANGE.matcher(lp.line());
            if (range.find()) {
                int min = parseInt(range.group(1));
                int max = parseInt(range.group(2));
                if (min > 0 && max >= min && dedupeKeys.add("WORD_COUNT")) {
                    extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.WORD_COUNT,
                            "Word Count Range (" + min + "–" + max + " words)",
                            "Submission must be between " + min + " and " + max + " words.",
                            lp.line(), lp.page(), "min:" + min + ",max:" + max, true, order++));
                }
                continue;
            }
            Matcher minM = WORD_MIN.matcher(lp.line());
            if (minM.find()) {
                int min = parseInt(minM.group(1));
                if (min > 0 && dedupeKeys.add("WORD_COUNT_MIN")) {
                    extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.WORD_COUNT,
                            "Minimum Word Count (" + min + " words)",
                            "Submission must contain at least " + min + " words.",
                            lp.line(), lp.page(), "min:" + min, true, order++));
                }
            }
            Matcher maxM = WORD_MAX.matcher(lp.line());
            if (maxM.find()) {
                int max = parseInt(maxM.group(1));
                if (max > 0 && dedupeKeys.add("WORD_COUNT_MAX")) {
                    extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.WORD_COUNT,
                            "Maximum Word Count (" + max + " words)",
                            "Submission must not exceed " + max + " words.",
                            lp.line(), lp.page(), "max:" + max, true, order++));
                }
            }
        }

        // 2. Required sections
        for (LineWithPage lp : lines) {
            String lower = lp.line().toLowerCase(Locale.ROOT);
            boolean likelySectionLine = lower.contains("section") || lower.contains("include")
                    || lower.contains("must contain") || lower.contains("required")
                    || lp.line().matches("^[-*•\\d.)]+\\s+.+")
                    || lower.contains("structure");
            if (!likelySectionLine) continue;

            for (Map.Entry<String, String> entry : TRACKED_SECTIONS.entrySet()) {
                if (containsWholePhrase(lower, entry.getKey()) && dedupeKeys.add("SECTION:" + entry.getValue())) {
                    extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.REQUIRED_SECTION,
                            "Required Section: " + entry.getValue(),
                            "The submission must include a substantive '" + entry.getValue() + "' section.",
                            lp.line(), lp.page(), entry.getValue(), true, order++));
                }
            }
        }

        // 3. Citation style
        for (LineWithPage lp : lines) {
            String lower = lp.line().toLowerCase(Locale.ROOT);
            String detectedStyle = null;
            String label = null;
            if (lower.contains("apa 7") || lower.contains("apa7") || containsWholePhrase(lower, "apa")) {
                detectedStyle = "APA_7"; label = "APA 7";
            } else if (lower.contains("mla 9") || lower.contains("mla9") || containsWholePhrase(lower, "mla")) {
                detectedStyle = "MLA_9"; label = "MLA 9";
            } else if (containsWholePhrase(lower, "ieee")) {
                detectedStyle = "IEEE"; label = "IEEE";
            } else if (containsWholePhrase(lower, "harvard")) {
                detectedStyle = "HARVARD"; label = "Harvard";
            }
            if (detectedStyle != null && dedupeKeys.add("CITATION_STYLE")) {
                extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.CITATION_STYLE,
                        "Citation Style: " + label,
                        "In-text citations and reference list must follow " + label + " referencing conventions.",
                        lp.line(), lp.page(), detectedStyle, true, order++));
            }
        }

        // 4. Minimum references
        for (LineWithPage lp : lines) {
            Matcher m = MIN_REFS.matcher(lp.line());
            if (m.find() && dedupeKeys.add("MIN_REFERENCES")) {
                int count = Integer.parseInt(m.group(1));
                extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.MIN_REFERENCES,
                        "Minimum References (" + count + "+ sources)",
                        "Include at least " + count + " references in the bibliography/reference list.",
                        lp.line(), lp.page(), "min:" + count, true, order++));
            }
        }

        // 5. Required diagrams, figures, or tables
        for (LineWithPage lp : lines) {
            Matcher m = FIGURE_OR_TABLE_COUNT.matcher(lp.line());
            if (m.find()) {
                String numStr = m.group(1);
                String noun = m.group(2).toLowerCase(Locale.ROOT);
                String kind = noun.startsWith("table") ? "table" : "figure";
                int minCount = (numStr != null && !numStr.isBlank()) ? Integer.parseInt(numStr) : 1;
                if (dedupeKeys.add("VISUAL:" + kind)) {
                    String title = kind.equals("table")
                            ? "Required Tables (at least " + minCount + ")"
                            : "Required Figures / Diagrams (at least " + minCount + ")";
                    extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.DIAGRAM_OR_TABLE,
                            title,
                            lp.line(),
                            lp.line(), lp.page(), kind + ":" + minCount, true, order++));
                }
            }
        }

        // 6. Formatting & submission format instructions
        for (LineWithPage lp : lines) {
            String lower = lp.line().toLowerCase(Locale.ROOT);
            if ((lower.contains("submit as") || lower.contains("submission format") || lower.contains("file format")
                    || lower.contains("upload a ")) && dedupeKeys.add("SUBMISSION_FORMAT")) {
                String expectedFmt = null;
                if (lower.contains("pdf")) expectedFmt = "PDF";
                else if (lower.contains("docx") || lower.contains("word")) expectedFmt = "DOCX";
                else if (lower.contains("pptx") || lower.contains("powerpoint")) expectedFmt = "PPTX";
                extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.SUBMISSION_INSTRUCTION,
                        expectedFmt != null ? "Submission File Format (" + expectedFmt + ")" : "Submission Instructions",
                        lp.line(),
                        lp.line(), lp.page(), expectedFmt != null ? "format:" + expectedFmt : null, true, order++));
            } else if ((lower.contains("times new roman") || lower.contains("arial") || lower.contains("12pt")
                    || lower.contains("12-point") || lower.contains("double-spaced") || lower.contains("1.5 line spacing")
                    || lower.contains("margins")) && dedupeKeys.add("FORMATTING:" + Math.min(lp.line().length(), 25))) {
                extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.FORMATTING,
                        "Document Formatting Requirement",
                        lp.line(),
                        lp.line(), lp.page(), null, true, order++));
            }
        }

        // 7. Rubric criteria, learning objectives, presentation, and deadlines
        boolean inObjectivesBlock = false;
        for (LineWithPage lp : lines) {
            String line = lp.line();
            String lower = line.toLowerCase(Locale.ROOT);

            if (lower.contains("learning objective") || lower.contains("course objective")) {
                inObjectivesBlock = true;
                continue;
            }
            if (inObjectivesBlock && (lower.contains("rubric") || lower.contains("submission")
                    || lower.contains("section") || lower.contains("grading"))) {
                inObjectivesBlock = false;
            }

            if (inObjectivesBlock && line.length() >= 18 && dedupeKeys.add("LO:" + lower.substring(0, Math.min(30, lower.length())))) {
                extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.LEARNING_OBJECTIVE,
                        "Learning Objective",
                        line.replaceAll("^[-*•\\d.)]+\\s*", ""),
                        line, lp.page(), null, true, order++));
                continue;
            }

            Matcher rubricM = RUBRIC_WEIGHT.matcher(line);
            if (rubricM.matches() && line.length() <= 160) {
                String criterion = rubricM.group(1).replaceAll("^[-*•\\d.)]+\\s*", "").trim();
                String weight = rubricM.group(2);
                if (criterion.length() >= 5 && dedupeKeys.add("RUBRIC:" + criterion.toLowerCase(Locale.ROOT))) {
                    extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.RUBRIC_CRITERION,
                            "Rubric: " + truncate(criterion, 80) + " (" + weight + ")",
                            line,
                            line, lp.page(), "weight:" + weight, true, order++));
                }
            }

            Matcher presM = PRESENTATION_PATTERN.matcher(line);
            if (presM.find() && dedupeKeys.add("PRESENTATION")) {
                extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.PRESENTATION,
                        "Presentation Requirement",
                        line,
                        line, lp.page(), presM.group(1), true, order++));
            }

            Matcher dueM = DEADLINE_PATTERN.matcher(line);
            if (dueM.find() && dedupeKeys.add("DEADLINE")) {
                extracted.add(buildItem(assignmentId, reqDocument.getId(), RequirementCategory.DEADLINE,
                        "Stated Deadline",
                        "Deadline stated in brief: " + dueM.group(1).trim(),
                        line, lp.page(), dueM.group(1).trim(), true, order++));
            }
        }

        return extracted;
    }

    private RequirementItem buildItem(
            UUID assignmentId,
            UUID sourceDocId,
            RequirementCategory category,
            String title,
            String description,
            String sourceQuote,
            Integer sourcePage,
            String expectedValue,
            boolean mandatory,
            int order
    ) {
        return new RequirementItem(
                UUID.randomUUID(),
                assignmentId,
                sourceDocId,
                category,
                truncate(title, 250),
                description,
                truncate(sourceQuote, 500),
                sourcePage,
                expectedValue,
                mandatory,
                ExtractionSource.RULE_ENGINE,
                order
        );
    }

    private List<LineWithPage> flattenLinesWithPages(String fullText, List<DocumentSection> sections) {
        List<LineWithPage> out = new ArrayList<>();
        if (sections != null && !sections.isEmpty()) {
            for (DocumentSection s : sections) {
                Integer page = s.getPageNumber() != null ? s.getPageNumber() : 1;
                if (s.getHeading() != null && !s.getHeading().isBlank() && !"Document Overview".equals(s.getHeading())) {
                    out.add(new LineWithPage(s.getHeading().trim(), page));
                }
                for (String raw : s.getContentText().split("\\r?\\n")) {
                    String trimmed = raw.trim();
                    if (!trimmed.isEmpty()) {
                        out.add(new LineWithPage(trimmed, page));
                    }
                }
            }
            if (!out.isEmpty()) return out;
        }
        for (String raw : fullText.split("\\r?\\n")) {
            String trimmed = raw.trim();
            if (!trimmed.isEmpty()) {
                out.add(new LineWithPage(trimmed, 1));
            }
        }
        return out;
    }

    private boolean containsWholePhrase(String text, String phrase) {
        return Pattern.compile("\\b" + Pattern.quote(phrase) + "\\b").matcher(text).find();
    }

    private int parseInt(String raw) {
        return Integer.parseInt(raw.replace(",", "").trim());
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }

    private record LineWithPage(String line, Integer page) {}
}
