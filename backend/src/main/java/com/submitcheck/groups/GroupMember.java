package com.submitcheck.groups;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "group_members")
public class GroupMember {

    @Id
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "member_name", nullable = false, length = 150)
    private String memberName;

    @Column(name = "member_email", nullable = false, length = 255)
    private String memberEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private GroupRole role = GroupRole.MEMBER;

    @Column(name = "preferred_focus", length = 120)
    private String preferredFocus;

    @Column(name = "availability_hours", nullable = false)
    private int availabilityHours = 6;

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    protected GroupMember() {}

    public GroupMember(
            UUID id,
            UUID groupId,
            UUID userId,
            String memberName,
            String memberEmail,
            GroupRole role,
            String preferredFocus,
            int availabilityHours
    ) {
        this.id = id;
        this.groupId = groupId;
        this.userId = userId;
        this.memberName = memberName;
        this.memberEmail = memberEmail;
        this.role = role != null ? role : GroupRole.MEMBER;
        this.preferredFocus = preferredFocus;
        this.availabilityHours = availabilityHours > 0 ? availabilityHours : 6;
        this.joinedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getGroupId() { return groupId; }
    public UUID getUserId() { return userId; }
    public String getMemberName() { return memberName; }
    public String getMemberEmail() { return memberEmail; }
    public GroupRole getRole() { return role; }
    public String getPreferredFocus() { return preferredFocus; }
    public int getAvailabilityHours() { return availabilityHours; }
    public Instant getJoinedAt() { return joinedAt; }

    public void setUserId(UUID userId) { this.userId = userId; }
    public void setMemberName(String memberName) { this.memberName = memberName; }
    public void setRole(GroupRole role) { this.role = role; }
    public void setPreferredFocus(String preferredFocus) { this.preferredFocus = preferredFocus; }
    public void setAvailabilityHours(int availabilityHours) { this.availabilityHours = availabilityHours; }
}
