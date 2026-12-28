package com.submitcheck.presentations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PresentationPlanRepository extends JpaRepository<PresentationPlan, UUID> {
    List<PresentationPlan> findByGroupIdOrderByCreatedAtDesc(UUID groupId);
}
