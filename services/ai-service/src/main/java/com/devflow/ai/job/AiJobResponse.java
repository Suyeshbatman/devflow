package com.devflow.ai.job;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.time.Instant;
import java.util.UUID;

public record AiJobResponse(UUID id, JobType type, JobStatus status,
                            Instant createdAt, Instant startedAt, Instant finishedAt,
                            String error,
                            JsonNode result) {     // null until SUCCEEDED

    // [STATIC METHOD] [PARAMETER] jsonMapper: needed to parse the stored text into a tree.
    public static AiJobResponse from(AiJob job, JsonMapper jsonMapper) {
        // [METHOD CALL] readTree(text) → a JsonNode tree (no target class needed).
        JsonNode result = job.getResultJson() == null ? null : jsonMapper.readTree(job.getResultJson());
        return new AiJobResponse(job.getId(), job.getType(), job.getStatus(), job.getCreatedAt(),
                job.getStartedAt(), job.getFinishedAt(), job.getError(), result);
    }
}
