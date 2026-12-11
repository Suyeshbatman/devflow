package com.devflow.ai.ratelimit;

// [CLASS]
public class RateLimitExceededException extends RuntimeException {

    // [FIELD]
    private final long retryAfterSeconds;

    // [CONSTRUCTOR]
    public RateLimitExceededException(long limit, long retryAfterSeconds) {
        super("AI request limit of " + limit + " per hour reached");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public long retryAfterSeconds() {
        return retryAfterSeconds;
    }
}
