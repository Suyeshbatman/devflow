package com.devflow.notification.event;

import java.time.Instant;
import java.time.Instant;
import java.util.UUID;

// [RECORD]
public record AiJobCompletedEvent(UUID jobId, UUID ownerId, String jobType, String status, Instant occurredAt) {
}
