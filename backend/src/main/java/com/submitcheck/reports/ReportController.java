package com.submitcheck.reports;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.analysis.AnalysisDtos;
import com.submitcheck.analysis.AnalysisService;
import com.submitcheck.auth.UserPrincipal;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ReportController {

    private final AnalysisService analysisService;
    private final ReportExportService exportService;
    private final ObjectMapper objectMapper;

    public ReportController(
            AnalysisService analysisService,
            ReportExportService exportService,
            ObjectMapper objectMapper
    ) {
        this.analysisService = analysisService;
        this.exportService = exportService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/reports")
    public List<AnalysisDtos.AnalysisSummaryDto> listReports(@AuthenticationPrincipal UserPrincipal principal) {
        return analysisService.listForUser(principal.id());
    }

    @GetMapping("/analyses/{analysisId}/report")
    public ResponseEntity<byte[]> downloadReport(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID analysisId,
            @RequestParam(defaultValue = "markdown") String format
    ) throws Exception {
        AnalysisDtos.AnalysisDetailDto detail = analysisService.getDetail(analysisId, principal.id());
        String slug = detail.run().assignmentTitle().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (slug.isBlank()) slug = "submitcheck";

        if ("json".equalsIgnoreCase(format)) {
            byte[] json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(detail);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename(slug + "-report.json").build().toString())
                    .body(json);
        }

        byte[] markdown = exportService.renderMarkdown(detail).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "markdown", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(slug + "-report.md").build().toString())
                .body(markdown);
    }
}
