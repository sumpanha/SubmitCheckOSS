package com.submitcheck.reports;

import com.submitcheck.analysis.AnalysisDtos;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Service
public class ReportExportService {

    private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ISO_LOCAL_DATE_TIME.withZone(ZoneOffset.UTC);

    public String renderMarkdown(AnalysisDtos.AnalysisDetailDto detail) {
        var run = detail.run();
        var doc = detail.submissionDocument();
        StringBuilder md = new StringBuilder();

        md.append("# SubmitCheck Analysis Report\n\n");
        md.append("- **Assignment:** ").append(run.assignmentTitle()).append("\n");
        md.append("- **Submission File:** ").append(doc.originalFilename())
                .append(" (`").append(doc.fileFormat()).append("`, ")
                .append(doc.wordCount() != null ? doc.wordCount() : 0).append(" words, ")
                .append(doc.pageCount() != null ? doc.pageCount() : 0).append(" page(s)/slide(s))\n");
        md.append("- **Engine Version:** `").append(run.engineVersion()).append("`\n");
        md.append("- **Generated At (UTC):** ").append(ISO_UTC.format(run.completedAt() != null ? run.completedAt() : run.startedAt())).append("\n\n");

        md.append("## Readiness Summary\n\n");
        md.append(run.summaryText()).append("\n\n");
        md.append("| Status | Count |\n|---|---:|\n");
        md.append("| Met | ").append(run.metCount()).append(" |\n");
        md.append("| Partially Met | ").append(run.partiallyMetCount()).append(" |\n");
        md.append("| Not Met | ").append(run.notMetCount()).append(" |\n");
        md.append("| Needs Manual Review | ").append(run.manualReviewCount()).append(" |\n");
        md.append("| Unable to Determine | ").append(run.unableToDetermineCount()).append(" |\n\n");

        md.append("> **Disclaimer:** ").append(run.disclaimerText()).append("\n\n");

        md.append("## Detailed Findings\n\n");
        int idx = 1;
        for (var f : detail.findings()) {
            md.append("### ").append(idx++).append(". ").append(f.requirementTitle())
                    .append(" — `").append(f.status()).append("`\n\n");
            md.append("- **Category:** `").append(f.requirementCategory()).append("`\n");
            md.append("- **Check Method:** `").append(f.checkMethod()).append("`\n");
            md.append("- **Feedback Source:** ").append(f.aiAssisted() ? "AI-Assisted Suggestion" : "Deterministic Rule Check").append("\n");
            md.append("- **Explanation:** ").append(f.explanation()).append("\n");
            if (f.evidenceHeading() != null || f.evidencePage() != null) {
                md.append("- **Document Reference:** ");
                if (f.evidencePage() != null) md.append("Page/Slide ").append(f.evidencePage());
                if (f.evidenceHeading() != null) {
                    if (f.evidencePage() != null) md.append(" · ");
                    md.append("Section \"").append(f.evidenceHeading()).append("\"");
                }
                if (f.evidenceParagraphIndex() != null) {
                    md.append(" (Paragraph #").append(f.evidenceParagraphIndex() + 1).append(")");
                }
                md.append("\n");
            }
            if (f.evidenceExcerpt() != null && !f.evidenceExcerpt().isBlank()) {
                md.append("- **Evidence Excerpt:** > ").append(f.evidenceExcerpt()).append("\n");
            }
            if (f.recommendation() != null && !f.recommendation().isBlank()) {
                md.append("- **Recommended Improvement:** ").append(f.recommendation()).append("\n");
            }
            md.append("\n");
        }

        return md.toString();
    }
}
