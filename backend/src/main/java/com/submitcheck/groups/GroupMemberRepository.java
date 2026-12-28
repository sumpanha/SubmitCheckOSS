package com.submitcheck.groups;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GroupMemberRepository extends JpaRepository<GroupMember, UUID> {
    List<GroupMember> findByGroupIdOrderByJoinedAtAsc(UUID groupId);
    List<GroupMember> findByUserId(UUID userId);
    List<GroupMember> findByMemberEmailIgnoreCase(String email);
    Optional<GroupMember> findByGroupIdAndMemberEmailIgnoreCase(UUID groupId, String email);
    boolean existsByGroupIdAndUserId(UUID groupId, UUID userId);
    boolean existsByGroupIdAndMemberEmailIgnoreCase(UUID groupId, String email);
}
