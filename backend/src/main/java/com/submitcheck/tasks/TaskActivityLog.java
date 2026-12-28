package com.submitcheck.tasks;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "task_activity_logs")
public class TaskActivityLog {

    @Id
    private UUID id;

    @Column(name = "group_id", nullable = false)
    private UUID groupId;

    @Column(name = "task_id")
    private UUID taskId;

    @Column(name = "actor_name", nullable = false, length = 150)
    private String actorName;

    @Column(name = "action_summary", nullable = false, length = 500)
    private String actionSummary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TaskActivityLog() {}

    public TaskActivityLog(UUID id, UUID groupId, UUID taskId, String actorName, String actionSummary) {
        this.id = id;
        this.groupId = groupId;
        this.taskId = taskId;
        this.actorName = actorName;
        this.actionSummary = actionSummary;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getGroupId() { return groupId; }
    public UUID getTaskId() { return taskId; }
    public String getActorName() { return actorName; }
    public String getActionSummary() { return actionSummary; }
    public Instant getCreatedAt() { return createdAt; }
}
