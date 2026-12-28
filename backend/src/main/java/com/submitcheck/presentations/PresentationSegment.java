package com.submitcheck.presentations;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "presentation_segments")
public class PresentationSegment {

    @Id
    private UUID id;

    @Column(name = "plan_id", nullable = false)
    private UUID planId;

    @Column(name = "segment_order", nullable = false)
    private int segmentOrder;

    @Column(name = "member_id")
    private UUID memberId;

    @Column(name = "speaker_name", nullable = false, length = 150)
    private String speakerName;

    @Column(name = "section_title", nullable = false, length = 255)
    private String sectionTitle;

    @Column(name = "topics_json", nullable = false, columnDefinition = "TEXT")
    private String topicsJson;

    @Column(name = "speaking_notes", nullable = false, columnDefinition = "TEXT")
    private String speakingNotes;

    @Column(name = "transition_cue", columnDefinition = "TEXT")
    private String transitionCue;

    @Column(name = "allocated_seconds", nullable = false)
    private int allocatedSeconds = 180;

    @Column(name = "source_section_heading", length = 300)
    private String sourceSectionHeading;

    @Column(name = "source_page")
    private Integer sourcePage;

    protected PresentationSegment() {}

    public PresentationSegment(
            UUID id,
            UUID planId,
            int segmentOrder,
            UUID memberId,
            String speakerName,
            String sectionTitle,
            String topicsJson,
            String speakingNotes,
            String transitionCue,
            int allocatedSeconds,
            String sourceSectionHeading,
            Integer sourcePage
    ) {
        this.id = id;
        this.planId = planId;
        this.segmentOrder = segmentOrder;
        this.memberId = memberId;
        this.speakerName = speakerName;
        this.sectionTitle = sectionTitle;
        this.topicsJson = topicsJson;
        this.speakingNotes = speakingNotes;
        this.transitionCue = transitionCue;
        this.allocatedSeconds = allocatedSeconds;
        this.sourceSectionHeading = sourceSectionHeading;
        this.sourcePage = sourcePage;
    }

    public UUID getId() { return id; }
    public UUID getPlanId() { return planId; }
    public int getSegmentOrder() { return segmentOrder; }
    public UUID getMemberId() { return memberId; }
    public String getSpeakerName() { return speakerName; }
    public String getSectionTitle() { return sectionTitle; }
    public String getTopicsJson() { return topicsJson; }
    public String getSpeakingNotes() { return speakingNotes; }
    public String getTransitionCue() { return transitionCue; }
    public int getAllocatedSeconds() { return allocatedSeconds; }
    public String getSourceSectionHeading() { return sourceSectionHeading; }
    public Integer getSourcePage() { return sourcePage; }

    public void setMemberId(UUID memberId) { this.memberId = memberId; }
    public void setSpeakerName(String speakerName) { this.speakerName = speakerName; }
    public void setSectionTitle(String sectionTitle) { this.sectionTitle = sectionTitle; }
    public void setSpeakingNotes(String speakingNotes) { this.speakingNotes = speakingNotes; }
    public void setTransitionCue(String transitionCue) { this.transitionCue = transitionCue; }
    public void setAllocatedSeconds(int allocatedSeconds) { this.allocatedSeconds = allocatedSeconds; }
}
