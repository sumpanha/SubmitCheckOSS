package com.submitcheck.similarity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SimilarityCheckRepository extends JpaRepository<SimilarityCheck, UUID> {
    List<SimilarityCheck> findByAssignmentIdOrderByCreatedAtDesc(UUID assignmentId);
}
