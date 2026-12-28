package com.submitcheck.analysis;

import com.submitcheck.auth.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/assignments/{assignmentId}/analyses")
    @ResponseStatus(HttpStatus.CREATED)
    public AnalysisDtos.AnalysisDetailDto run(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @RequestBody(required = false) AnalysisDtos.RunAnalysisRequest request
    ) {
        UUID docId = request != null ? request.submissionDocumentId() : null;
        return analysisService.runAnalysis(assignmentId, principal.id(), docId);
    }

    @GetMapping("/assignments/{assignmentId}/analyses")
    public List<AnalysisDtos.AnalysisSummaryDto> listForAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return analysisService.listForAssignment(assignmentId, principal.id());
    }

    @GetMapping("/analyses/{analysisId}")
    public AnalysisDtos.AnalysisDetailDto getDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID analysisId
    ) {
        return analysisService.getDetail(analysisId, principal.id());
    }
}
