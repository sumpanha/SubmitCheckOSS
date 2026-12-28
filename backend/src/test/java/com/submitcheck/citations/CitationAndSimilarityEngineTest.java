package com.submitcheck.citations;

import com.submitcheck.documents.DocumentSection;
import com.submitcheck.similarity.SimilarityEngine;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CitationAndSimilarityEngineTest {

    private final CitationAnalyzerEngine citationEngine = new CitationAnalyzerEngine();
    private final SimilarityEngine similarityEngine = new SimilarityEngine();

    @Test
    void detectsUnmatchedCitationsDuplicatesStyleMixingAndInvalidDoi() {
        UUID docId = UUID.randomUUID();
        List<DocumentSection> sections = List.of(
                new DocumentSection(UUID.randomUUID(), docId, 0, "Introduction", 1, 1, 0, 2, 40,
                        "Prior studies confirm structured verification works (Smith, 2023). Another source was cited [1] and (Ghost, 2020)."),
                new DocumentSection(UUID.randomUUID(), docId, 1, "References", 1, 2, 3, 6, 60,
                        "Smith, J. (2023). Automated Academic Feedback. Journal of EdTech. doi:10.1000/valid-doi\n"
                                + "Smith, J. (2023). Automated Academic Feedback. Journal of EdTech. doi:10.1000/valid-doi\n"
                                + "Uncited, A. (2021). Unused Study on Grading Systems. doi:bad-doi-value")
        );

        String fullText = sections.get(0).getContentText() + "\n" + sections.get(1).getContentText();
        var result = citationEngine.analyze(fullText, sections, CitationStyle.APA_7, null);

        assertThat(result.inTextCount()).isEqualTo(3);
        assertThat(result.referenceCount()).isEqualTo(3);
        assertThat(result.issues()).extracting(CitationDtos.CitationIssueDto::type)
                .contains(
                        CitationIssueType.INCONSISTENT_STYLE,
                        CitationIssueType.DUPLICATE_REFERENCE,
                        CitationIssueType.UNMATCHED_IN_TEXT,
                        CitationIssueType.UNCITED_REFERENCE,
                        CitationIssueType.DOI_VALIDATION
                );
    }

    @Test
    void detectsExactAndNearDuplicatePassagesInAuthorizedSources() {
        String submission = "Distributed consensus algorithms allow replicated state machines to tolerate node crashes cleanly. "
                + "Our experiments evaluated failover recovery latency across five simulated regional servers. "
                + "Completely original closing analysis of our campus dataset with unique observations.";

        var authorizedSource = new SimilarityEngine.ComparisonSource(
                "Course Lecture Notes",
                "Authorized Collection · CS410",
                "Distributed consensus algorithms allow replicated state machines to tolerate node crashes cleanly. "
                        + "Earlier experiments evaluated failover recovery latency across five simulated regional cluster servers."
        );

        var out = similarityEngine.compare(submission, List.of(authorizedSource));

        assertThat(out.exactMatchCount()).isEqualTo(1);
        assertThat(out.nearDuplicateCount()).isEqualTo(1);
        assertThat(out.overallSimilarityPercent()).isGreaterThan(40.0);
        assertThat(out.matches()).hasSize(2);
    }
}
