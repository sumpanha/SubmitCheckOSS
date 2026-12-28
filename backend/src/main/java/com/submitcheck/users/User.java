package com.submitcheck.users;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private UserRole role = UserRole.STUDENT;

    @Column(length = 200)
    private String institution;

    @Column(name = "ai_consent_enabled", nullable = false)
    private boolean aiConsentEnabled = false;

    @Column(name = "ai_detection_enabled", nullable = false)
    private boolean aiDetectionEnabled = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {}

    public User(UUID id, String email, String passwordHash, String fullName, UserRole role, String institution) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role != null ? role : UserRole.STUDENT;
        this.institution = institution;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public UserRole getRole() { return role; }
    public String getInstitution() { return institution; }
    public boolean isAiConsentEnabled() { return aiConsentEnabled; }
    public boolean isAiDetectionEnabled() { return aiDetectionEnabled; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setInstitution(String institution) { this.institution = institution; }
    public void setAiConsentEnabled(boolean aiConsentEnabled) { this.aiConsentEnabled = aiConsentEnabled; }
    public void setAiDetectionEnabled(boolean aiDetectionEnabled) { this.aiDetectionEnabled = aiDetectionEnabled; }
}
