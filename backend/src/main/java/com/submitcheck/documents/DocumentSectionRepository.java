package com.submitcheck.documents;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentSectionRepository extends JpaRepository<DocumentSection, UUID> {
    List<DocumentSection> findByDocumentIdOrderBySectionOrderAsc(UUID documentId);
    void deleteByDocumentId(UUID documentId);
}
