package com.submitcheck.requirements;

import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assignments/{assignmentId}/requirements")
public class RequirementController {

    private final RequirementService requirementService;

    public RequirementController(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    @PostMapping("/extract")
    public List<RequirementItemDto> extract(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @RequestParam(required = false) UUID documentId
    ) {
        return requirementService.extractFromRequirementDocument(assignmentId, principal.id(), documentId);
    }

    @GetMapping
    public List<RequirementItemDto> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return requirementService.list(assignmentId, principal.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequirementItemDto create(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody CreateRequirementRequest request
    ) {
        return requirementService.create(assignmentId, principal.id(), request);
    }

    @PatchMapping("/{requirementId}")
    public RequirementItemDto update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @PathVariable UUID requirementId,
            @Valid @RequestBody UpdateRequirementRequest request
    ) {
        return requirementService.update(assignmentId, requirementId, principal.id(), request);
    }

    @DeleteMapping("/{requirementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @PathVariable UUID requirementId
    ) {
        requirementService.delete(assignmentId, requirementId, principal.id());
    }

    @PostMapping("/confirm")
    public List<RequirementItemDto> confirm(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return requirementService.confirmAll(assignmentId, principal.id());
    }
}
