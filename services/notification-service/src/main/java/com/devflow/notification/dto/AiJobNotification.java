package com.devflow.notification.dto;

import java.time.Instant;
import java.util.UUID;

// [RECORD]
public record AiJobNotification(String type, UUID jobId, String status, String message, Instant occurredAt) {
}
