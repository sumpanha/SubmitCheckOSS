package com.submitcheck.analysis;

import com.submitcheck.documents.Document;
import com.submitcheck.documents.DocumentSection;
import com.submitcheck.documents.FileFormat;
import com.submitcheck.requirements.RequirementCategory;
import com.submitcheck.requirements.RequirementItem;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic, provider-independent requirement comparison engine.
 * Evaluates confirmed assignment requirements against the parsed student submission
 * without relying on naive keyword-only satisfaction.
 */
@Service
public class RequirementComparisonEngine {

    public static final String ENGINE_VERSION = "deterministic-1.0";
    public static final String ACADEMIC_DISCLAIMER =
            "SubmitCheck provides structured preparation feedback based on rule-based document inspection. "
            + "It does not guarantee grades, academic approval, plagiarism-free status, or AI-authorship accuracy. "
            + "Review every finding—especially items marked 'Needs manual review'—against your lecturer's rubric before submitting.";

    private static final int MIN_SUBSTANTIVE_SECTION_WORDS = 35;
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("(?i)\\b(todo|tbd|lorem ipsum|coming soon|insert here|placeholder)\\b");
    private static final Pattern MIN_PATTERN = Pattern.compile("min:(\\d+)");
    private static final Pattern MAX_PATTERN = Pattern.compile("max:(\\d+)");
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "from", "must", "should", "will", "have",
            "your", "their", "about", "into", "using", "include", "including", "required", "section",
            "assignment", "report", "document", "submission", "students", "student", "rubric", "criteria"
    );

    private static final Map<String, List<String>> SECTION_ALIASES = Map.ofEntries(
            Map.entry("abstract", List.of("abstract", "summary")),
            Map.entry("executive summary", List.of("executive summary", "summary")),
            Map.entry("introduction", List.of("introduction", "overview", "background")),
            Map.entry("problem statement", List.of("problem statement", "problem definition", "motivation")),
            Map.entry("literature review", List.of("literature review", "related work", "background research")),
            Map.entry("methodology", List.of("methodology", "methods", "research method", "approach")),
            Map.entry("system design", List.of("system design", "design", "architecture", "system architecture")),
            Map.entry("system architecture", List.of("system architecture", "architecture", "system design")),
            Map.entry("implementation", List.of("implementation", "development", "prototype")),
            Map.entry("testing", List.of("testing", "test plan", "verification", "quality assurance")),
            Map.entry("evaluation", List.of("evaluation", "experiments", "benchmark", "analysis")),
            Map.entry("results", List.of("results", "findings", "experimental results", "outcomes")),
            Map.entry("discussion", List.of("discussion", "interpretation", "critical analysis")),
            Map.entry("limitations", List.of("limitations", "threats to validity", "constraints")),
            Map.entry("conclusion", List.of("conclusion", "conclusions", "summary and conclusion")),
            Map.entry("references", List.of("references", "bibliography", "works cited"))
    );

    public List<RequirementFinding> evaluate(
            UUID runId,
            List<RequirementItem> requirements,
            Document submission,
            List<DocumentSection> submissionSections
    ) {
        boolean isMediaOnly = submission.getFileFormat() == FileFormat.MP4;
        boolean lowTextDensity = !isMediaOnly
                && (submission.getWordCount() == null || submission.getWordCount() < 10)
                && (submission.getPageCount() != null && submission.getPageCount() > 0);

        List<RequirementFinding> findings = new ArrayList<>();
        for (RequirementItem req : requirements) {
            findings.add(evaluateSingle(runId, req, submission, submissionSections, isMediaOnly, lowTextDensity));
        }
        return findings;
    }

    private RequirementFinding evaluateSingle(
            UUID runId,
            RequirementItem req,
            Document submission,
            List<DocumentSection> sections,
            boolean isMediaOnly,
            boolean lowTextDensity
    ) {
        if (req.getCategory() == RequirementCategory.SUBMISSION_INSTRUCTION
                || req.getCategory() == RequirementCategory.FORMATTING) {
            return evaluateFormattingOrSubmission(runId, req, submission);
        }

        if (isMediaOnly) {
            return finding(runId, req, FindingStatus.UNABLE_TO_DETERMINE, "MEDIA_CONTENT_LIMITATION",
                    "The uploaded submission is an MP4 video file without an attached text transcript; automated text inspection cannot verify '" + req.getTitle() + "'.",
                    null, 1, "Video Media Summary", null,
                    "Review the video manually against this requirement, or upload your written report/script alongside the recording.");
        }

        if (lowTextDensity) {
            return finding(runId, req, FindingStatus.UNABLE_TO_DETERMINE, "LOW_TEXT_DENSITY_GUARD",
                    "The uploaded file contains almost no extractable text (it may be a scanned image-only PDF). SubmitCheck will not guess whether '" + req.getTitle() + "' is met.",
                    null, null, null, null,
                    "Export a text-selectable PDF or DOCX from your editor so SubmitCheck can inspect headings, word count, and citations accurately.");
        }

        return switch (req.getCategory()) {
            case REQUIRED_SECTION -> evaluateRequiredSection(runId, req, sections);
            case WORD_COUNT -> evaluateWordCount(runId, req, submission);
            case MIN_REFERENCES -> evaluateMinReferences(runId, req, submission, sections);
            case CITATION_STYLE -> evaluateCitationStyle(runId, req, submission);
            case DIAGRAM_OR_TABLE -> evaluateDiagramOrTable(runId, req, submission);
            case DEADLINE -> finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "EXTERNAL_DEADLINE_CHECK",
                    "Submission deadlines depend on your institutional portal clock and cannot be verified solely from file contents.",
                    req.getSourceQuote(), null, null, null,
                    "Confirm the exact cutoff date and timezone in your university LMS before uploading.");
            case PRESENTATION -> evaluatePresentation(runId, req, submission, sections);
            case RUBRIC_CRITERION, LEARNING_OBJECTIVE, OTHER -> evaluateTopicalCriterion(runId, req, sections);
            default -> evaluateTopicalCriterion(runId, req, sections);
        };
    }

    private RequirementFinding evaluateRequiredSection(UUID runId, RequirementItem req, List<DocumentSection> sections) {
        String targetName = (req.getExpectedValue() != null && !req.getExpectedValue().isBlank())
                ? req.getExpectedValue().trim()
                : req.getTitle().replaceFirst("(?i)^Required Section:\\s*", "").trim();
        String targetLower = targetName.toLowerCase(Locale.ROOT);
        List<String> aliases = SECTION_ALIASES.getOrDefault(targetLower, List.of(targetLower));

        DocumentSection matched = null;
        for (DocumentSection s : sections) {
            String normalizedHeading = normalizeHeading(s.getHeading());
            for (String alias : aliases) {
                if (normalizedHeading.equals(alias) || normalizedHeading.contains(alias)) {
                    matched = s;
                    break;
                }
            }
            if (matched != null) break;
        }

        if (matched != null) {
            String body = matched.getContentText() != null ? matched.getContentText().trim() : "";
            int words = matched.getWordCount();
            boolean hasPlaceholder = PLACEHOLDER_PATTERN.matcher(body).find();
            boolean isReferences = targetLower.contains("reference") || targetLower.contains("bibliography");
            int threshold = isReferences ? 12 : MIN_SUBSTANTIVE_SECTION_WORDS;

            if (hasPlaceholder) {
                return finding(runId, req, FindingStatus.PARTIALLY_MET, "SECTION_PLACEHOLDER_CHECK",
                        "Section heading '" + matched.getHeading() + "' was found, but placeholder text (e.g., TODO/TBD) was detected inside it.",
                        excerpt(body, 220), matched.getPageNumber(), matched.getHeading(), matched.getParagraphStart(),
                        "Replace all placeholder text in '" + matched.getHeading() + "' with complete academic content before submitting.");
            }

            if (words < threshold) {
                return finding(runId, req, FindingStatus.PARTIALLY_MET, "SECTION_DEPTH_CHECK",
                        "Section heading '" + matched.getHeading() + "' was located, but it contains only " + words
                                + " words (below the substantive depth threshold of " + threshold + " words). Presence of a heading alone does not satisfy a required section.",
                        excerpt(body, 220), matched.getPageNumber(), matched.getHeading(), matched.getParagraphStart(),
                        "Expand '" + matched.getHeading() + "' with full analysis, supporting details, and evidence.");
            }

            return finding(runId, req, FindingStatus.MET, "SECTION_DEPTH_CHECK",
                    "Found dedicated section '" + matched.getHeading() + "' with substantive content (" + words + " words).",
                    excerpt(body, 220), matched.getPageNumber(), matched.getHeading(), matched.getParagraphStart(),
                    "Verify the section's content covers all lecturer sub-prompts and rubric nuances.");
        }

        // Fallback: check if topic appears inside another section without a dedicated heading
        BestEvidence fallback = findBestEvidence(List.of(targetLower), sections);
        if (fallback != null && fallback.section().getWordCount() >= 40) {
            return finding(runId, req, FindingStatus.PARTIALLY_MET, "SECTION_HEADING_FALLBACK",
                    "No dedicated '" + targetName + "' heading was found, although related terms appear inside '" + fallback.section().getHeading() + "'.",
                    fallback.excerpt(), fallback.section().getPageNumber(), fallback.section().getHeading(), fallback.paragraphIndex(),
                    "Add a clearly labeled '" + targetName + "' heading so graders can immediately verify this requirement.");
        }

        return finding(runId, req, FindingStatus.NOT_MET, "SECTION_HEADING_CHECK",
                "No section matching '" + targetName + "' (or common aliases) was found in the submitted document.",
                null, null, null, null,
                "Add a dedicated '" + targetName + "' section with thorough, rubric-aligned content.");
    }

    private RequirementFinding evaluateWordCount(UUID runId, RequirementItem req, Document submission) {
        Integer actual = submission.getWordCount();
        if (actual == null) {
            return finding(runId, req, FindingStatus.UNABLE_TO_DETERMINE, "WORD_COUNT_BOUNDS",
                    "Word count could not be computed for this submission.", null, null, null, null,
                    "Verify word count manually in your word processor.");
        }

        String spec = req.getExpectedValue() != null ? req.getExpectedValue() : "";
        Integer min = extractBound(MIN_PATTERN, spec);
        Integer max = extractBound(MAX_PATTERN, spec);

        if (min == null && max == null) {
            return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "WORD_COUNT_BOUNDS",
                    "Submission has " + actual + " words, but no structured numeric min/max bound was configured on this requirement.",
                    "Computed submission word count: " + actual + " words.", 1, null, null,
                    "Edit this requirement's expected value (e.g., min:1500,max:2500) to enable automated range verification.");
        }

        boolean belowMin = min != null && actual < min;
        boolean aboveMax = max != null && actual > max;

        if (!belowMin && !aboveMax) {
            return finding(runId, req, FindingStatus.MET, "WORD_COUNT_BOUNDS",
                    "Submission word count (" + actual + " words) is within the required range (" + formatRange(min, max) + ").",
                    "Extracted document length: " + actual + " words across " + submission.getPageCount() + " page(s).",
                    1, null, null,
                    "Confirm whether your lecturer excludes titles, tables, or references from the official word count.");
        }

        if (belowMin) {
            int deficit = min - actual;
            boolean close = deficit <= Math.max(50, (int) Math.round(min * 0.10));
            return finding(runId, req, close ? FindingStatus.PARTIALLY_MET : FindingStatus.NOT_MET, "WORD_COUNT_BOUNDS",
                    "Submission contains " + actual + " words, which is " + deficit + " words below the required minimum of " + min + " words.",
                    "Extracted word count: " + actual + " vs minimum " + min + ".", 1, null, null,
                    "Expand underrepresented analytical sections by at least " + deficit + " words without adding filler.");
        }

        int excess = actual - max;
        boolean close = excess <= Math.max(50, (int) Math.round(max * 0.10));
        return finding(runId, req, close ? FindingStatus.PARTIALLY_MET : FindingStatus.NOT_MET, "WORD_COUNT_BOUNDS",
                "Submission contains " + actual + " words, which exceeds the maximum limit of " + max + " words by " + excess + " words.",
                "Extracted word count: " + actual + " vs maximum " + max + ".", 1, null, null,
                "Tighten prose and trim redundant repetition by at least " + excess + " words.");
    }

    private RequirementFinding evaluateMinReferences(
            UUID runId,
            RequirementItem req,
            Document submission,
            List<DocumentSection> sections
    ) {
        int actualRefs = submission.getReferenceCount() != null ? submission.getReferenceCount() : 0;
        Integer min = extractBound(MIN_PATTERN, req.getExpectedValue() != null ? req.getExpectedValue() : "");
        int target = min != null ? min : 1;

        DocumentSection refSection = sections.stream()
                .filter(s -> s.getHeading().toLowerCase(Locale.ROOT).matches(".*(reference|bibliography|works cited).*"))
                .findFirst().orElse(null);
        Integer page = refSection != null ? refSection.getPageNumber() : null;
        String heading = refSection != null ? refSection.getHeading() : null;
        String quote = refSection != null ? excerpt(refSection.getContentText(), 200) : null;

        if (actualRefs >= target) {
            return finding(runId, req, FindingStatus.MET, "REFERENCE_COUNT_CHECK",
                    "Detected " + actualRefs + " reference entries, meeting the minimum requirement of " + target + " references.",
                    quote, page, heading, refSection != null ? refSection.getParagraphStart() : null,
                    "Double-check that every bibliography entry is peer-reviewed/authorized and cited in-text.");
        }
        if (actualRefs > 0) {
            return finding(runId, req, FindingStatus.PARTIALLY_MET, "REFERENCE_COUNT_CHECK",
                    "Detected " + actualRefs + " reference entries, which is fewer than the required minimum of " + target + ".",
                    quote, page, heading, refSection != null ? refSection.getParagraphStart() : null,
                    "Add at least " + (target - actualRefs) + " additional credible sources and cite them in the body text.");
        }
        return finding(runId, req, FindingStatus.NOT_MET, "REFERENCE_COUNT_CHECK",
                "No reference entries were detected (minimum required: " + target + ").",
                null, null, null, null,
                "Add a dedicated 'References' section containing at least " + target + " properly formatted entries.");
    }

    private RequirementFinding evaluateCitationStyle(UUID runId, RequirementItem req, Document submission) {
        String expected = req.getExpectedValue() != null ? req.getExpectedValue().toUpperCase(Locale.ROOT) : "";
        String detected = submission.getDetectedCitationStyle() != null ? submission.getDetectedCitationStyle() : "UNKNOWN";

        if (expected.isBlank()) {
            return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "CITATION_STYLE_HEURISTIC",
                    "Detected dominant in-text citation pattern: " + detected + ". Confirm manually against the brief.",
                    null, null, null, null,
                    "Inspect in-text citations and bibliography punctuation manually.");
        }

        if (expected.equals(detected)) {
            return finding(runId, req, FindingStatus.MET, "CITATION_STYLE_HEURISTIC",
                    "In-text citation markers align with " + expected + " conventions.",
                    "Detected dominant citation pattern: " + detected + ".", null, null, null,
                    "Perform a final manual pass on bibliography italics, punctuation, and DOIs for strict " + expected + " compliance.");
        }

        if ("UNKNOWN".equals(detected)) {
            return finding(runId, req, FindingStatus.PARTIALLY_MET, "CITATION_STYLE_HEURISTIC",
                    "Expected " + expected + " citations, but no standard in-text citation markers were recognized.",
                    "Detected citation style: NONE/UNKNOWN.", null, null, null,
                    "Ensure in-text citations follow " + expected + " format (for example, APA 7 uses '(Author, Year)' and IEEE uses '[1]').");
        }

        return finding(runId, req, FindingStatus.NOT_MET, "CITATION_STYLE_HEURISTIC",
                "Expected " + expected + " citation style, but the document primarily uses " + detected + "-style in-text markers.",
                "Expected: " + expected + " | Detected: " + detected, null, null, null,
                "Convert in-text citations and bibliography entries consistently to " + expected + ".");
    }

    private RequirementFinding evaluateDiagramOrTable(UUID runId, RequirementItem req, Document submission) {
        String spec = req.getExpectedValue() != null ? req.getExpectedValue().toLowerCase(Locale.ROOT) : "";
        boolean wantsTable = spec.startsWith("table");
        int expectedCount = 1;
        if (spec.contains(":")) {
            try {
                expectedCount = Integer.parseInt(spec.split(":")[1].trim());
            } catch (NumberFormatException ignored) {}
        }

        int actual = wantsTable
                ? (submission.getTableCount() != null ? submission.getTableCount() : 0)
                : (submission.getFigureCount() != null ? submission.getFigureCount() : 0);
        String label = wantsTable ? "table(s)" : "figure(s)/diagram(s)";

        if (actual >= expectedCount) {
            return finding(runId, req, FindingStatus.MET, "VISUAL_ELEMENT_COUNT",
                    "Detected " + actual + " " + label + ", satisfying the required minimum of " + expectedCount + ".",
                    "Document visual inventory: " + submission.getFigureCount() + " figure(s), " + submission.getTableCount() + " table(s).",
                    null, null, null,
                    "Verify that every figure/table has a numbered caption and is discussed in the body text.");
        }

        if (actual > 0) {
            return finding(runId, req, FindingStatus.PARTIALLY_MET, "VISUAL_ELEMENT_COUNT",
                    "Detected " + actual + " " + label + ", below the required count of " + expectedCount + ".",
                    "Document visual inventory: " + submission.getFigureCount() + " figure(s), " + submission.getTableCount() + " table(s).",
                    null, null, null,
                    "Add the remaining " + (expectedCount - actual) + " labeled " + label + ".");
        }

        if (submission.getFileFormat() == FileFormat.PDF) {
            return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "VISUAL_CAPTION_CHECK",
                    "No labeled " + label + " captions (e.g., 'Figure 1:', 'Table 1:') were found in PDF text. Uncaptioned vector diagrams cannot be confirmed automatically.",
                    null, null, null, null,
                    "Confirm visually that the required " + label + " are present and add clear numbered captions.");
        }

        return finding(runId, req, FindingStatus.NOT_MET, "VISUAL_ELEMENT_COUNT",
                "No embedded or captioned " + label + " were detected (required: at least " + expectedCount + ").",
                null, null, null, null,
                "Insert the required " + label + " with clear numbered captions and reference them in the text.");
    }

    private RequirementFinding evaluateFormattingOrSubmission(UUID runId, RequirementItem req, Document submission) {
        String expected = req.getExpectedValue() != null ? req.getExpectedValue().toUpperCase(Locale.ROOT) : "";
        if (expected.startsWith("FORMAT:")) {
            String requiredFormat = expected.substring("FORMAT:".length()).trim();
            boolean matches = submission.getFileFormat().name().equalsIgnoreCase(requiredFormat);
            if (matches) {
                return finding(runId, req, FindingStatus.MET, "FILE_FORMAT_CHECK",
                        "Submitted file format is " + submission.getFileFormat() + ", matching the required " + requiredFormat + " format.",
                        "Uploaded file: " + submission.getOriginalFilename() + " (" + submission.getFileFormat() + ")",
                        1, null, null,
                        "Double-check any LMS filename conventions before final upload.");
            }
            return finding(runId, req, FindingStatus.NOT_MET, "FILE_FORMAT_CHECK",
                    "Required submission format is " + requiredFormat + ", but the uploaded file is " + submission.getFileFormat() + ".",
                    "Uploaded file: " + submission.getOriginalFilename() + " (" + submission.getFileFormat() + ")",
                    1, null, null,
                    "Export your document as " + requiredFormat + " and re-upload it for verification.");
        }

        return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "VISUAL_FORMATTING_REVIEW",
                "Visual layout rules (typography, margins, line spacing, cover page styling) require manual inspection in your document viewer.",
                "Uploaded file: " + submission.getOriginalFilename(),
                1, null, null,
                "Review font family, font size, margins, and line spacing directly against the assignment brief.");
    }

    private RequirementFinding evaluatePresentation(
            UUID runId,
            RequirementItem req,
            Document submission,
            List<DocumentSection> sections
    ) {
        if (submission.getFileFormat() == FileFormat.PPTX) {
            return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "SLIDE_DECK_INSPECTION",
                    "Uploaded PowerPoint deck has " + submission.getPageCount() + " slide(s) and " + submission.getWordCount() + " words. Rehearse timing to confirm duration compliance.",
                    "Slide count: " + submission.getPageCount(), 1, sections.isEmpty() ? null : sections.get(0).getHeading(), 0,
                    "Run a timed rehearsal and verify speaker transitions match the presentation requirement.");
        }
        return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "PRESENTATION_ARTIFACT_CHECK",
                "This requirement refers to a presentation/demo while the analyzed file is a " + submission.getFileFormat() + " document.",
                null, null, null, null,
                "Upload your PPTX slide deck or MP4 presentation recording to validate presentation materials.");
    }

    private RequirementFinding evaluateTopicalCriterion(
            UUID runId,
            RequirementItem req,
            List<DocumentSection> sections
    ) {
        List<String> keywords = extractMeaningfulKeywords(req.getTitle() + " " + req.getDescription());
        if (keywords.isEmpty()) {
            return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "MANUAL_RUBRIC_REVIEW",
                    "This criterion requires qualitative human judgment against the grading rubric.",
                    null, null, null, null,
                    "Read through your submission and verify this rubric criterion is thoroughly addressed.");
        }

        BestEvidence best = findBestEvidence(keywords, sections);
        if (best == null || best.matchedKeywordCount() == 0) {
            return finding(runId, req, FindingStatus.NOT_MET, "TOPICAL_EVIDENCE_SCAN",
                    "No clear topical evidence related to '" + req.getTitle() + "' was located in the submission text.",
                    null, null, null, null,
                    "Address '" + req.getTitle() + "' explicitly with clear analysis and supporting evidence.");
        }

        double coverage = (double) best.matchedKeywordCount() / Math.min(keywords.size(), 5);
        if (coverage >= 0.5 && best.section().getWordCount() >= 30) {
            // Never claim a subjective rubric criterion is automatically MET from keywords alone
            return finding(runId, req, FindingStatus.NEEDS_MANUAL_REVIEW, "TOPICAL_EVIDENCE_SCAN",
                    "Relevant discussion was found under '" + best.section().getHeading() + "' (matched "
                            + best.matchedKeywordCount() + " topical term(s)), but qualitative rubric mastery requires manual review.",
                    best.excerpt(), best.section().getPageNumber(), best.section().getHeading(), best.paragraphIndex(),
                    "Review the highlighted passage to confirm depth, critical reasoning, and alignment with full rubric marks.");
        }

        return finding(runId, req, FindingStatus.PARTIALLY_MET, "TOPICAL_EVIDENCE_SCAN",
                "Only limited topical overlap was found under '" + best.section().getHeading() + "' for '" + req.getTitle() + "'.",
                best.excerpt(), best.section().getPageNumber(), best.section().getHeading(), best.paragraphIndex(),
                "Strengthen your coverage of '" + req.getTitle() + "' with concrete examples, evidence, and explicit linkage to the brief.");
    }

    private BestEvidence findBestEvidence(List<String> keywords, List<DocumentSection> sections) {
        BestEvidence best = null;
        for (DocumentSection s : sections) {
            String combined = (s.getHeading() + "\n" + s.getContentText()).toLowerCase(Locale.ROOT);
            int hits = 0;
            String firstMatchedKeyword = null;
            for (String kw : keywords) {
                if (combined.contains(kw)) {
                    hits++;
                    if (firstMatchedKeyword == null) firstMatchedKeyword = kw;
                }
            }
            if (hits > 0 && (best == null || hits > best.matchedKeywordCount())) {
                String[] paragraphs = s.getContentText().split("\\r?\\n");
                int matchedParaOffset = 0;
                String bestPara = s.getContentText();
                for (int i = 0; i < paragraphs.length; i++) {
                    if (firstMatchedKeyword != null && paragraphs[i].toLowerCase(Locale.ROOT).contains(firstMatchedKeyword)) {
                        matchedParaOffset = i;
                        bestPara = paragraphs[i];
                        break;
                    }
                }
                best = new BestEvidence(s, hits, s.getParagraphStart() + matchedParaOffset, excerpt(bestPara, 240));
            }
        }
        return best;
    }

    private List<String> extractMeaningfulKeywords(String text) {
        if (text == null) return List.of();
        LinkedHashSet<String> tokens = new LinkedHashSet<>();
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (raw.length() >= 4 && !STOP_WORDS.contains(raw) && !raw.matches("\\d+")) {
                tokens.add(raw);
            }
        }
        return new ArrayList<>(tokens);
    }

    private RequirementFinding finding(
            UUID runId,
            RequirementItem req,
            FindingStatus status,
            String checkMethod,
            String explanation,
            String evidenceExcerpt,
            Integer evidencePage,
            String evidenceHeading,
            Integer evidenceParagraphIndex,
            String recommendation
    ) {
        return new RequirementFinding(
                UUID.randomUUID(),
                runId,
                req.getId(),
                req.getTitle(),
                req.getCategory(),
                status,
                checkMethod,
                explanation,
                evidenceExcerpt,
                evidencePage,
                evidenceHeading,
                evidenceParagraphIndex,
                recommendation,
                false
        );
    }

    private String normalizeHeading(String heading) {
        if (heading == null) return "";
        return heading.toLowerCase(Locale.ROOT)
                .replaceFirst("^slide\\s+\\d+[:.\\-\\s]*", "")
                .replaceFirst("^\\d+(?:\\.\\d+)*[.):]?\\s*", "")
                .replaceAll("[^a-z\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private Integer extractBound(Pattern pattern, String value) {
        Matcher m = pattern.matcher(value);
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    private String formatRange(Integer min, Integer max) {
        if (min != null && max != null) return min + "–" + max + " words";
        if (min != null) return "minimum " + min + " words";
        return "maximum " + max + " words";
    }

    private String excerpt(String text, int maxLen) {
        if (text == null || text.isBlank()) return null;
        String clean = text.replaceAll("\\s+", " ").trim();
        return clean.length() <= maxLen ? clean : clean.substring(0, maxLen - 1) + "…";
    }

    private record BestEvidence(DocumentSection section, int matchedKeywordCount, int paragraphIndex, String excerpt) {}
}
