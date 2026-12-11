package com.devflow.ai.job;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_jobs")
public class AiJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private JobType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JobStatus status;

    @Column(name = "request_json", nullable = false, columnDefinition = "text", updatable = false)
    private String requestJson;

    @Column(name = "result_json", columnDefinition = "text")
    private String resultJson;

    @Column(length = 1000)
    private String error;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected AiJob() {
    }

    // [CONSTRUCTOR] A new job is always QUEUED.
    public AiJob(UUID ownerId, JobType type, String requestJson) {
        this.ownerId = ownerId;
        this.type = type;
        this.requestJson = requestJson;
        this.status = JobStatus.QUEUED;
        this.createdAt = Instant.now();
    }

    // [METHOD] Record the outcome. The error is cut to fit the 1000-character column.
    public void finish(JobStatus finalStatus, String resultJson, String error) {
        this.status = finalStatus;
        this.resultJson = resultJson;
        this.error = (error == null || error.length() <= 1000) ? error : error.substring(0, 1000);
        this.finishedAt = Instant.now();
    }

    // [METHOD]
    public boolean isOwnedBy(UUID userId) {
        return ownerId.equals(userId);
    }

    // Getters
    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public JobType getType() { return type; }
    public JobStatus getStatus() { return status; }
    public String getRequestJson() { return requestJson; }
    public String getResultJson() { return resultJson; }
    public String getError() { return error; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
}
