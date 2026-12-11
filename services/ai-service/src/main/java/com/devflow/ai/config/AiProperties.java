package com.devflow.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "devflow.ai")
public record AiProperties(
        String provider,
        Claude claude,
        Retry retry,          // [RECORD COMPONENT] NEW: devflow.ai.retry.*
        RateLimit rateLimit,  // [RECORD COMPONENT] NEW: devflow.ai.rate-limit.*  (kebab-case → camelCase)
        Cache cache           // [RECORD COMPONENT] NEW: devflow.ai.cache.*
) {

    public record Claude(String apiKey, String baseUrl, String apiVersion, String model,
                         int maxTokens, Duration timeout) {
        @Override
        public String toString() {
            return "Claude[baseUrl=" + baseUrl + ", model=" + model + ", apiKey=****]";
        }
    }

    // [RECORD] Retry settings.
    public record Retry(int maxAttempts, Duration initialDelay, Duration maxDelay) {
    }

    // [RECORD] Rate-limit settings.
    public record RateLimit(int requestsPerHour) {
    }

    // [RECORD] Result-cache settings.
    public record Cache(Duration ttl) {
    }
}