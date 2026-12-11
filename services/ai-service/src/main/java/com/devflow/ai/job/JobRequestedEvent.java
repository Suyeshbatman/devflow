package com.devflow.ai.job;

import java.util.UUID;

// [RECORD] On ai.job-requested: "please run job X".
public record JobRequestedEvent(UUID jobId) {
}
