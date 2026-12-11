package com.devflow.ai.job;

import java.util.UUID;

public class JobNotFoundException extends RuntimeException {
    public JobNotFoundException(UUID id) {
        super("AI job " + id + " was not found");
    }
}
