package com.submitcheck.similarity;

import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assignments/{assignmentId}/similarity")
public class SimilarityController {

    private final SimilarityService similarityService;

    public SimilarityController(SimilarityService similarityService) {
        this.similarityService = similarityService;
    }

    @GetMapping("/corpus")
    public List<SimilarityDtos.CorpusDocumentDto> listCorpus(@AuthenticationPrincipal UserPrincipal principal) {
        return similarityService.listCorpus(principal.id());
    }

    @PostMapping("/corpus")
    @ResponseStatus(HttpStatus.CREATED)
    public SimilarityDtos.CorpusDocumentDto addCorpus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody SimilarityDtos.AddCorpusDocumentRequest request
    ) {
        return similarityService.addCorpusDocument(assignmentId, principal.id(), request);
    }

    @DeleteMapping("/corpus/{corpusId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCorpus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID corpusId
    ) {
        similarityService.deleteCorpusDocument(corpusId, principal.id());
    }

    @PostMapping("/check")
    @ResponseStatus(HttpStatus.CREATED)
    public SimilarityDtos.SimilarityCheckDto check(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @RequestParam(required = false) UUID documentId
    ) {
        return similarityService.runSimilarityCheck(assignmentId, principal.id(), documentId);
    }

    @GetMapping
    public List<SimilarityDtos.SimilarityCheckDto> listChecks(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return similarityService.listChecks(assignmentId, principal.id());
    }
}
