package com.submitcheck.citations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CitationCheckRepository extends JpaRepository<CitationCheck, UUID> {
    List<CitationCheck> findByAssignmentIdOrderByCreatedAtDesc(UUID assignmentId);
}
