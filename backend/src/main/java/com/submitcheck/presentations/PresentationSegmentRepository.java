package com.submitcheck.presentations;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PresentationSegmentRepository extends JpaRepository<PresentationSegment, UUID> {
    List<PresentationSegment> findByPlanIdOrderBySegmentOrderAsc(UUID planId);
}
