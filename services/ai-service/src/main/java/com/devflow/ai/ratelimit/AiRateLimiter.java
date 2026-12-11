package com.devflow.ai.ratelimit;

import com.devflow.ai.config.AiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class AiRateLimiter {

    // [CONSTANT]s
    private static final Logger log = LoggerFactory.getLogger(AiRateLimiter.class);
    private static final long WINDOW_SECONDS = 3600;

    // [FIELD]s [BG-STARTUP ①]
    private final StringRedisTemplate redis;
    private final int requestsPerHour;

    // [CONSTRUCTOR]
    public AiRateLimiter(StringRedisTemplate redis, AiProperties properties) {
        this.redis = redis;
        this.requestsPerHour = properties.rateLimit().requestsPerHour();
    }

    // [METHOD] Count this request and decide.
    public RateLimitDecision tryAcquire(String userId) {
        long now = Instant.now().getEpochSecond();
        // [LOCAL VARIABLE] The window NUMBER: every second of one clock hour gives the same number.
        long window = now / WINDOW_SECONDS;
        long secondsUntilReset = (window + 1) * WINDOW_SECONDS - now;
        String key = "ai-rate:" + userId + ":" + window;

        try {
            // [METHOD CALL] [BG-REQUEST ②] INCR: add 1 and return the new value, atomically (creates the key at 0 first).
            Long count = redis.opsForValue().increment(key);
            if (count != null && count == 1) {
                // The first request this hour → expire a little after the window ends (self-cleaning).
                redis.expire(key, Duration.ofSeconds(WINDOW_SECONDS + 60));
            }
            long used = count == null ? 0 : count;
            return new RateLimitDecision(used <= requestsPerHour, requestsPerHour,
                    Math.max(0, requestsPerHour - used), secondsUntilReset);
        } catch (RuntimeException ex) {
            // FAIL OPEN: no Redis → allow the request (the provider-side spending limit is the backstop).
            log.warn("Rate limiter unavailable, allowing request for {}: {}", userId, ex.getMessage());
            return new RateLimitDecision(true, requestsPerHour, requestsPerHour, secondsUntilReset);
        }
    }
}
