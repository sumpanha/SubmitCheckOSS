package com.submitcheck.presentations;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PresentationDtos {
    private PresentationDtos() {}

    public record GeneratePresentationRequest(
            @Size(max = 255) String title,
            @Min(3) @Max(90) Integer totalDurationMinutes,
            UUID submissionDocumentId
    ) {}

    public record UpdateSegmentRequest(
            UUID memberId,
            @Size(min = 2, max = 255) String sectionTitle,
            @Min(30) @Max(3600) Integer allocatedSeconds,
            @Size(max = 4000) String speakingNotes,
            @Size(max = 1000) String transitionCue
    ) {}

    public record SegmentDto(
            UUID id,
            int segmentOrder,
            UUID memberId,
            String speakerName,
            String sectionTitle,
            List<String> topics,
            String speakingNotes,
            String transitionCue,
            int allocatedSeconds,
            String sourceSectionHeading,
            Integer sourcePage
    ) {}

    public record PresentationPlanDto(
            UUID id,
            UUID groupId,
            UUID assignmentId,
            UUID sourceDocumentId,
            String sourceDocumentFilename,
            String title,
            int totalDurationMinutes,
            List<String> practiceChecklist,
            List<SegmentDto> segments,
            Instant createdAt,
            Instant updatedAt
    ) {}
}
