package com.submitcheck.citations;

import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assignments/{assignmentId}/citations")
public class CitationController {

    private final CitationService citationService;

    public CitationController(CitationService citationService) {
        this.citationService = citationService;
    }

    @PostMapping("/check")
    @ResponseStatus(HttpStatus.CREATED)
    public CitationDtos.CitationCheckDto check(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody CitationDtos.RunCitationCheckRequest request
    ) {
        return citationService.runCheck(assignmentId, principal.id(), request);
    }

    @GetMapping
    public List<CitationDtos.CitationCheckDto> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return citationService.listChecks(assignmentId, principal.id());
    }
}
