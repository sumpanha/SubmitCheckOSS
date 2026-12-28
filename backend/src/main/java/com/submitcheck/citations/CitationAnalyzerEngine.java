package com.submitcheck.citations;

import com.submitcheck.documents.DocumentSection;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic Citation & Reference analyzer supporting APA 7, MLA 9, IEEE, and Harvard.
 * Flags missing entries, unmatched citations, duplicates, style inconsistencies,
 * incomplete bibliographic details, and malformed DOIs with suggested fixes
 * without silently rewriting student references.
 */
@Service
public class CitationAnalyzerEngine {

    public static final String DISCLAIMER =
            "Citation checks highlight structural mismatches, style inconsistencies, and missing metadata for your review. "
            + "SubmitCheck never silently rewrites academic references—verify all formatting details against your department's official style guide.";

    private static final Pattern APA_IN_TEXT = Pattern.compile("\\(([A-Z][A-Za-z\\-]+)(?:\\s+(?:&|and)\\s+[A-Z][A-Za-z\\-]+|\\s+et\\s+al\\.)?,\\s*((?:19|20)\\d{2}[a-z]?)(?:,\\s*p{1,2}\\.\\s*\\d+)?\\)");
    private static final Pattern HARVARD_IN_TEXT = Pattern.compile("\\(([A-Z][A-Za-z\\-]+)(?:\\s+and\\s+[A-Z][A-Za-z\\-]+|\\s+et\\s+al\\.)?\\s+((?:19|20)\\d{2}[a-z]?)(?::\\s*\\d+)?\\)");
    private static final Pattern MLA_IN_TEXT = Pattern.compile("\\(([A-Z][A-Za-z\\-]+)\\s+(\\d{1,4})\\)");
    private static final Pattern IEEE_IN_TEXT = Pattern.compile("\\[(\\d+)]");
    private static final Pattern YEAR_PATTERN = Pattern.compile("\\b(19|20)\\d{2}[a-z]?\\b");
    private static final Pattern DOI_CANDIDATE = Pattern.compile("(?i)(?:doi\\s*[:=]?\\s*|https?://(?:dx\\.)?doi\\.org/)([^\\s,;]+)");
    private static final Pattern VALID_DOI = Pattern.compile("^10\\.\\d{4,9}/[-._;()/:A-Za-z0-9]+$");

    public AnalysisOutput analyze(
            String fullText,
            List<DocumentSection> sections,
            CitationStyle targetStyle,
            String harvardVariant
    ) {
        if (fullText == null || fullText.isBlank()) {
            return new AnalysisOutput(0, 0, List.of(new CitationDtos.CitationIssueDto(
                    CitationIssueType.INCOMPLETE_METADATA,
                    "WARNING",
                    "",
                    "No extractable text was found to inspect citations or references.",
                    "Upload a text-selectable PDF, DOCX, or TXT document."
            )));
        }

        // Split body text vs References section
        StringBuilder bodyBuilder = new StringBuilder();
        List<String> refEntries = new ArrayList<>();
        boolean foundDedicatedRefSection = false;

        for (DocumentSection sec : sections) {
            String headingLower = sec.getHeading().toLowerCase(Locale.ROOT);
            if (headingLower.contains("reference") || headingLower.contains("bibliography") || headingLower.contains("works cited")) {
                foundDedicatedRefSection = true;
                for (String line : sec.getContentText().split("\\r?\\n")) {
                    String trimmed = line.trim();
                    if (trimmed.length() >= 15) {
                        refEntries.add(trimmed);
                    }
                }
            } else {
                bodyBuilder.append(sec.getContentText()).append("\n");
            }
        }

        String bodyText = foundDedicatedRefSection ? bodyBuilder.toString() : fullText;

        // Extract in-text citations by style
        List<InTextHit> apaHits = findAuthorYear(APA_IN_TEXT, bodyText, CitationStyle.APA_7);
        List<InTextHit> harvardHits = findAuthorYear(HARVARD_IN_TEXT, bodyText, CitationStyle.HARVARD);
        List<InTextHit> mlaHits = findAuthorYear(MLA_IN_TEXT, bodyText, CitationStyle.MLA_9);
        List<InTextHit> ieeeHits = findIeee(bodyText);

        List<InTextHit> allHits = new ArrayList<>();
        allHits.addAll(apaHits);
        allHits.addAll(harvardHits);
        allHits.addAll(mlaHits);
        allHits.addAll(ieeeHits);

        List<CitationDtos.CitationIssueDto> issues = new ArrayList<>();

        // 1. Style consistency checks
        Set<CitationStyle> detectedStyles = new LinkedHashSet<>();
        if (!apaHits.isEmpty()) detectedStyles.add(CitationStyle.APA_7);
        if (!harvardHits.isEmpty()) detectedStyles.add(CitationStyle.HARVARD);
        if (!mlaHits.isEmpty()) detectedStyles.add(CitationStyle.MLA_9);
        if (!ieeeHits.isEmpty()) detectedStyles.add(CitationStyle.IEEE);

        if (detectedStyles.size() > 1) {
            issues.add(new CitationDtos.CitationIssueDto(
                    CitationIssueType.INCONSISTENT_STYLE,
                    "HIGH",
                    "Detected styles: " + detectedStyles,
                    "Multiple citation styles appear in the same document (" + detectedStyles + ").",
                    "Standardize every in-text citation and bibliography entry to " + formatStyleLabel(targetStyle, harvardVariant) + "."
            ));
        }

        for (InTextHit hit : allHits) {
            if (hit.style() != targetStyle) {
                issues.add(new CitationDtos.CitationIssueDto(
                        CitationIssueType.INCONSISTENT_STYLE,
                        "MEDIUM",
                        hit.raw(),
                        "In-text citation " + hit.raw() + " looks like " + hit.style() + ", not target style " + formatStyleLabel(targetStyle, harvardVariant) + ".",
                        suggestInTextFormat(hit, targetStyle)
                ));
            }
        }

        // 2. Duplicate reference entries
        Set<String> seenNormalizedRefs = new HashSet<>();
        for (String ref : refEntries) {
            String normalized = ref.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
            String key = normalized.substring(0, Math.min(normalized.length(), 65));
            if (!seenNormalizedRefs.add(key)) {
                issues.add(new CitationDtos.CitationIssueDto(
                        CitationIssueType.DUPLICATE_REFERENCE,
                        "HIGH",
                        truncate(ref, 140),
                        "Possible duplicate bibliography entry detected.",
                        "Merge or remove the duplicate reference entry while preserving all in-text pointers."
                ));
            }
        }

        // 3. Cross-match in-text citations <-> reference entries
        Set<Integer> matchedRefIndices = new HashSet<>();
        for (InTextHit hit : allHits) {
            int matchedIdx = findMatchingReferenceIndex(hit, refEntries);
            if (matchedIdx < 0) {
                issues.add(new CitationDtos.CitationIssueDto(
                        CitationIssueType.UNMATCHED_IN_TEXT,
                        "HIGH",
                        hit.raw(),
                        "In-text citation " + hit.raw() + " has no matching entry in the References section.",
                        "Add a full bibliographic reference for " + hit.key() + " formatted in " + formatStyleLabel(targetStyle, harvardVariant) + "."
                ));
            } else {
                matchedRefIndices.add(matchedIdx);
            }
        }

        if (!allHits.isEmpty()) {
            for (int i = 0; i < refEntries.size(); i++) {
                if (!matchedRefIndices.contains(i)) {
                    issues.add(new CitationDtos.CitationIssueDto(
                            CitationIssueType.UNCITED_REFERENCE,
                            "MEDIUM",
                            truncate(refEntries.get(i), 140),
                            "Reference entry appears in the bibliography but no matching in-text citation was detected.",
                            "Cite this source in the body text where its claim is used, or remove it if unused."
                    ));
                }
            }
        }

        // 4. Individual reference entry format, completeness, and DOI validation
        for (String ref : refEntries) {
            boolean hasYear = YEAR_PATTERN.matcher(ref).find();
            if (!hasYear && targetStyle != CitationStyle.MLA_9) {
                issues.add(new CitationDtos.CitationIssueDto(
                        CitationIssueType.INCOMPLETE_METADATA,
                        "MEDIUM",
                        truncate(ref, 140),
                        "Reference entry appears to be missing a publication year.",
                        "Add the publication year (or 'n.d.' if no date is available) per " + formatStyleLabel(targetStyle, harvardVariant) + "."
                ));
            }
            if (ref.split("\\s+").length < 5) {
                issues.add(new CitationDtos.CitationIssueDto(
                        CitationIssueType.INCOMPLETE_METADATA,
                        "MEDIUM",
                        truncate(ref, 140),
                        "Reference entry is unusually short and may be missing author, title, or publisher details.",
                        "Verify author(s), year, title, journal/publisher, and DOI/URL are complete."
                ));
            }
            if (targetStyle == CitationStyle.APA_7 && hasYear && !ref.matches(".*\\((?:19|20)\\d{2}[a-z]?\\).*")) {
                issues.add(new CitationDtos.CitationIssueDto(
                        CitationIssueType.POTENTIAL_FORMAT_ISSUE,
                        "LOW",
                        truncate(ref, 140),
                        "APA 7 references normally enclose the publication year in parentheses, e.g., Author, A. (2024).",
                        "Wrap the publication year in parentheses immediately after the author list."
                ));
            }
            if (targetStyle == CitationStyle.IEEE && !ref.matches("^\\[\\d+]\\s+.*")) {
                issues.add(new CitationDtos.CitationIssueDto(
                        CitationIssueType.POTENTIAL_FORMAT_ISSUE,
                        "LOW",
                        truncate(ref, 140),
                        "IEEE bibliography entries should begin with a bracketed citation number such as [1].",
                        "Prefix each IEEE reference in order of appearance with [1], [2], etc."
                ));
            }

            Matcher doiM = DOI_CANDIDATE.matcher(ref);
            if (doiM.find()) {
                String doi = doiM.group(1).replaceAll("[.)]+$", "");
                if (!VALID_DOI.matcher(doi).matches()) {
                    issues.add(new CitationDtos.CitationIssueDto(
                            CitationIssueType.DOI_VALIDATION,
                            "MEDIUM",
                            doi,
                            "DOI string '" + doi + "' does not match standard Crossref DOI syntax (10.xxxx/...).",
                            "Verify the canonical DOI URL (https://doi.org/10.xxxx/...) on the publisher page."
                    ));
                }
            }
        }

        if (!foundDedicatedRefSection && !allHits.isEmpty()) {
            issues.add(new CitationDtos.CitationIssueDto(
                    CitationIssueType.INCOMPLETE_METADATA,
                    "HIGH",
                    "Missing References heading",
                    "In-text citations were detected, but no dedicated References / Bibliography / Works Cited section was found.",
                    "Add a clearly titled References section at the end of your document."
            ));
        }

        return new AnalysisOutput(allHits.size(), refEntries.size(), issues);
    }

    private List<InTextHit> findAuthorYear(Pattern pattern, String text, CitationStyle style) {
        List<InTextHit> hits = new ArrayList<>();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            hits.add(new InTextHit(m.group(0), m.group(1), m.group(2), style));
        }
        return hits;
    }

    private List<InTextHit> findIeee(String text) {
        List<InTextHit> hits = new ArrayList<>();
        Matcher m = IEEE_IN_TEXT.matcher(text);
        while (m.find()) {
            hits.add(new InTextHit(m.group(0), m.group(1), null, CitationStyle.IEEE));
        }
        return hits;
    }

    private int findMatchingReferenceIndex(InTextHit hit, List<String> refEntries) {
        if (hit.style() == CitationStyle.IEEE) {
            String prefix = "[" + hit.key() + "]";
            for (int i = 0; i < refEntries.size(); i++) {
                if (refEntries.get(i).startsWith(prefix)) return i;
            }
            int idx = Integer.parseInt(hit.key()) - 1;
            return (idx >= 0 && idx < refEntries.size()) ? idx : -1;
        }

        String authorLower = hit.key().toLowerCase(Locale.ROOT);
        for (int i = 0; i < refEntries.size(); i++) {
            String refLower = refEntries.get(i).toLowerCase(Locale.ROOT);
            boolean authorMatch = refLower.contains(authorLower);
            boolean yearMatch = hit.year() == null || refLower.contains(hit.year().toLowerCase(Locale.ROOT));
            if (authorMatch && yearMatch) {
                return i;
            }
        }
        return -1;
    }

    private String suggestInTextFormat(InTextHit hit, CitationStyle target) {
        return switch (target) {
            case APA_7 -> "Consider APA 7 format: (" + hit.key() + ", " + (hit.year() != null ? hit.year() : "Year") + ").";
            case HARVARD -> "Consider Harvard format: (" + hit.key() + " " + (hit.year() != null ? hit.year() : "Year") + ").";
            case MLA_9 -> "Consider MLA 9 format: (" + hit.key() + " PageNumber).";
            case IEEE -> "Consider IEEE numeric bracket format: [n] matching numbered bibliography order.";
        };
    }

    private String formatStyleLabel(CitationStyle style, String harvardVariant) {
        if (style == CitationStyle.HARVARD && harvardVariant != null && !harvardVariant.isBlank()) {
            return "Harvard (" + harvardVariant.trim() + ")";
        }
        return style.name().replace('_', ' ');
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private record InTextHit(String raw, String key, String year, CitationStyle style) {}
    public record AnalysisOutput(int inTextCount, int referenceCount, List<CitationDtos.CitationIssueDto> issues) {}
}
