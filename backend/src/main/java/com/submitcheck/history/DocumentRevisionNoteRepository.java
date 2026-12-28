package com.submitcheck.history;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentRevisionNoteRepository extends JpaRepository<DocumentRevisionNote, UUID> {
    List<DocumentRevisionNote> findByAssignmentIdOrderByCreatedAtDesc(UUID assignmentId);
}
