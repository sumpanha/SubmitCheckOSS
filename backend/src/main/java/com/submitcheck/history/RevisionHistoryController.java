package com.submitcheck.history;

import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assignments/{assignmentId}/history")
public class RevisionHistoryController {

    private final RevisionHistoryService historyService;

    public RevisionHistoryController(RevisionHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public RevisionHistoryDtos.RevisionTimelineDto timeline(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return historyService.getTimeline(assignmentId, principal.id());
    }

    @PostMapping("/notes")
    @ResponseStatus(HttpStatus.CREATED)
    public RevisionHistoryDtos.RevisionNoteDto addNote(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @Valid @RequestBody RevisionHistoryDtos.AddRevisionNoteRequest request
    ) {
        return historyService.addNote(assignmentId, principal.id(), request);
    }

    @GetMapping("/compare")
    public RevisionHistoryDtos.VersionDiffDto compare(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @RequestParam UUID fromDocId,
            @RequestParam UUID toDocId
    ) {
        return historyService.compareVersions(assignmentId, fromDocId, toDocId, principal.id());
    }
}
