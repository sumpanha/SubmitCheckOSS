package com.submitcheck.assignments;

import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public List<AssignmentDto> list(@AuthenticationPrincipal UserPrincipal principal) {
        return assignmentService.listForUser(principal.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentDto create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateAssignmentRequest request
    ) {
        return assignmentService.create(principal.id(), request);
    }

    @GetMapping("/{assignmentId}")
    public AssignmentDto get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return assignmentService.getById(assignmentId, principal.id());
    }

    @PatchMapping("/{assignmentId}")
    public AssignmentDto update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody UpdateAssignmentRequest request
    ) {
        return assignmentService.update(assignmentId, principal.id(), request);
    }

    @DeleteMapping("/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        assignmentService.delete(assignmentId, principal.id());
    }
}
