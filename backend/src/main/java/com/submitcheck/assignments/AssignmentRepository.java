package com.submitcheck.assignments;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {
    List<Assignment> findByOwnerIdOrderByUpdatedAtDesc(UUID ownerId);
}
