package com.submitcheck.documents;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByAssignmentIdOrderByCreatedAtDesc(UUID assignmentId);
    List<Document> findByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(UUID assignmentId, DocumentRole role);
    Optional<Document> findFirstByAssignmentIdAndDocumentRoleOrderByVersionNumberDesc(UUID assignmentId, DocumentRole role);
    int countByAssignmentIdAndDocumentRole(UUID assignmentId, DocumentRole role);
}
