package com.devflow.ai.structured;

// [RECORD] A GENERIC record: T is filled in by the caller (ReviewResult, PrSummaryResult, ...).
public record StructuredResult<T>(
        T value,              // [RECORD COMPONENT] the validated object
        String provider,      // [RECORD COMPONENT]
        String model,         // [RECORD COMPONENT]
        int inputTokens,      // [RECORD COMPONENT] summed over all attempts
        int outputTokens,     // [RECORD COMPONENT] summed over all attempts
        int attempts          // [RECORD COMPONENT] 1 or 2
) {
}
