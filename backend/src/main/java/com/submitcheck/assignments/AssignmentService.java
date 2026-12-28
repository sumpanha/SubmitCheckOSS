package com.submitcheck.assignments;

import com.submitcheck.common.exceptions.ForbiddenException;
import com.submitcheck.common.exceptions.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;

    public AssignmentService(AssignmentRepository assignmentRepository) {
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<AssignmentDto> listForUser(UUID userId) {
        return assignmentRepository.findByOwnerIdOrderByUpdatedAtDesc(userId)
                .stream()
                .map(AssignmentDto::from)
                .toList();
    }

    @Transactional
    public AssignmentDto create(UUID userId, CreateAssignmentRequest request) {
        Assignment assignment = new Assignment(
                UUID.randomUUID(),
                userId,
                request.title().trim(),
                request.courseCode() != null && !request.courseCode().isBlank() ? request.courseCode().trim() : null,
                request.description() != null && !request.description().isBlank() ? request.description().trim() : null,
                request.dueDate()
        );
        return AssignmentDto.from(assignmentRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public Assignment requireOwnedAssignment(UUID assignmentId, UUID userId) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found."));
        if (!assignment.getOwnerId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to access this assignment.");
        }
        return assignment;
    }

    @Transactional(readOnly = true)
    public AssignmentDto getById(UUID assignmentId, UUID userId) {
        return AssignmentDto.from(requireOwnedAssignment(assignmentId, userId));
    }

    @Transactional
    public AssignmentDto update(UUID assignmentId, UUID userId, UpdateAssignmentRequest request) {
        Assignment assignment = requireOwnedAssignment(assignmentId, userId);
        if (request.title() != null && !request.title().isBlank()) {
            assignment.setTitle(request.title().trim());
        }
        if (request.courseCode() != null) {
            assignment.setCourseCode(request.courseCode().isBlank() ? null : request.courseCode().trim());
        }
        if (request.description() != null) {
            assignment.setDescription(request.description().isBlank() ? null : request.description().trim());
        }
        if (request.dueDate() != null) {
            assignment.setDueDate(request.dueDate());
        }
        if (request.status() != null) {
            assignment.setStatus(request.status());
        }
        return AssignmentDto.from(assignmentRepository.save(assignment));
    }

    @Transactional
    public void delete(UUID assignmentId, UUID userId) {
        Assignment assignment = requireOwnedAssignment(assignmentId, userId);
        assignmentRepository.delete(assignment);
    }
}
