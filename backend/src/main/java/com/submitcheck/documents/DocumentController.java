package com.submitcheck.documents;

import com.submitcheck.auth.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/assignments/{assignmentId}/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentDetailDto upload(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @RequestParam("role") DocumentRole role,
            @RequestPart("file") MultipartFile file
    ) {
        return documentService.upload(assignmentId, principal.id(), role, file);
    }

    @GetMapping
    public List<DocumentDto> list(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId
    ) {
        return documentService.listForAssignment(assignmentId, principal.id());
    }

    @GetMapping("/{documentId}")
    public DocumentDetailDto get(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @PathVariable UUID documentId
    ) {
        return documentService.getDetail(assignmentId, documentId, principal.id());
    }

    @DeleteMapping("/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID assignmentId,
            @PathVariable UUID documentId
    ) {
        documentService.delete(assignmentId, documentId, principal.id());
    }
}
