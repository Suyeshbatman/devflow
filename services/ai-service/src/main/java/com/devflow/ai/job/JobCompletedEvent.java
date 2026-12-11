package com.devflow.ai.job;

import java.time.Instant;
import java.util.UUID;

// [RECORD] On ai.job-completed: "job X for user Y finished with status Z".
public record JobCompletedEvent(UUID eventId, UUID jobId, UUID ownerId,
                                JobType jobType, JobStatus status, Instant occurredAt) {
}
