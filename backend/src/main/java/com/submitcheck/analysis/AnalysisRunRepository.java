package com.submitcheck.analysis;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AnalysisRunRepository extends JpaRepository<AnalysisRun, UUID> {
    List<AnalysisRun> findByAssignmentIdOrderByStartedAtDesc(UUID assignmentId);
    List<AnalysisRun> findByTriggeredByOrderByStartedAtDesc(UUID triggeredBy);
}
