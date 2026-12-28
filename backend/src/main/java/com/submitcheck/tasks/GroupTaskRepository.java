package com.submitcheck.tasks;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface GroupTaskRepository extends JpaRepository<GroupTask, UUID> {
    List<GroupTask> findByGroupIdOrderByDisplayOrderAscCreatedAtAsc(UUID groupId);
    List<GroupTask> findByAssigneeMemberIdInOrderByDueDateAscCreatedAtDesc(Collection<UUID> memberIds);
    long countByGroupId(UUID groupId);
}
