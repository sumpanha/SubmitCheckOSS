package com.submitcheck.tasks;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TaskActivityLogRepository extends JpaRepository<TaskActivityLog, UUID> {
    List<TaskActivityLog> findTop30ByGroupIdOrderByCreatedAtDesc(UUID groupId);
}
