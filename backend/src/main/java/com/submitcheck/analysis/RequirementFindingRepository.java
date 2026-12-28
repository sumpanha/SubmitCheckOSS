package com.submitcheck.analysis;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RequirementFindingRepository extends JpaRepository<RequirementFinding, UUID> {
    List<RequirementFinding> findByAnalysisRunId(UUID analysisRunId);
}
