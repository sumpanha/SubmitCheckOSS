package com.submitcheck.requirements;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RequirementItemRepository extends JpaRepository<RequirementItem, UUID> {
    List<RequirementItem> findByAssignmentIdOrderByDisplayOrderAscCreatedAtAsc(UUID assignmentId);
    void deleteByAssignmentIdAndExtractionSource(UUID assignmentId, ExtractionSource source);
    long countByAssignmentId(UUID assignmentId);
}
