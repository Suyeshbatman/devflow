package com.devflow.ai.review;

// [RECORD]
public record ReviewResponse(
        ReviewResult review,   // [RECORD COMPONENT] the validated review
        String provider,       // [RECORD COMPONENT] "mock" or "claude"
        String model,          // [RECORD COMPONENT]
        int inputTokens,       // [RECORD COMPONENT] summed over all attempts
        int outputTokens,      // [RECORD COMPONENT] summed over all attempts
        int attempts           // [RECORD COMPONENT] 1 = valid first time; 2 = the repair retry was needed
) {
}
