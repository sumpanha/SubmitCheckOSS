package com.submitcheck.documents;

import java.util.List;

public record DocumentDetailDto(
        DocumentDto document,
        List<DocumentSectionDto> sections
) {}
