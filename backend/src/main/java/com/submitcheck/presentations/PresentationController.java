package com.submitcheck.presentations;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.submitcheck.auth.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PresentationController {

    private final PresentationService presentationService;
    private final ObjectMapper objectMapper;

    public PresentationController(PresentationService presentationService, ObjectMapper objectMapper) {
        this.presentationService = presentationService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/groups/{groupId}/presentations/generate")
    @ResponseStatus(HttpStatus.CREATED)
    public PresentationDtos.PresentationPlanDto generate(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId,
            @Valid @RequestBody(required = false) PresentationDtos.GeneratePresentationRequest request
    ) {
        return presentationService.generate(groupId, principal.id(), request);
    }

    @GetMapping("/groups/{groupId}/presentations")
    public List<PresentationDtos.PresentationPlanDto> listForGroup(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID groupId
    ) {
        return presentationService.listForGroup(groupId, principal.id());
    }

    @GetMapping("/presentations/{planId}")
    public PresentationDtos.PresentationPlanDto getPlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID planId
    ) {
        return presentationService.getPlan(planId, principal.id());
    }

    @PatchMapping("/presentations/{planId}/segments/{segmentId}")
    public PresentationDtos.PresentationPlanDto updateSegment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID planId,
            @PathVariable UUID segmentId,
            @Valid @RequestBody PresentationDtos.UpdateSegmentRequest request
    ) {
        return presentationService.updateSegment(planId, segmentId, principal.id(), request);
    }

    @GetMapping("/presentations/{planId}/export")
    public ResponseEntity<byte[]> exportPlan(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID planId,
            @RequestParam(required = false) UUID memberId,
            @RequestParam(defaultValue = "markdown") String format
    ) throws Exception {
        if ("json".equalsIgnoreCase(format)) {
            var plan = presentationService.getPlan(planId, principal.id());
            byte[] json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(plan);
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename("presentation-plan.json").build().toString())
                    .body(json);
        }

        String md = presentationService.renderExportMarkdown(planId, principal.id(), memberId);
        String filename = memberId != null ? "speaker-cue-sheet.md" : "presentation-plan.md";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "markdown", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(md.getBytes(StandardCharsets.UTF_8));
    }
}
