package com.devflow.ai.ratelimit;
// [RECORD]
public record RateLimitDecision(
        boolean allowed,          // may this request proceed?
        long limit,               // requests allowed per window
        long remaining,           // requests left in this window
        long secondsUntilReset    // when the window starts over
) {
}
