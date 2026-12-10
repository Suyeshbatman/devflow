package com.devflow.ai.provider;

// [RECORD] What we got back, in OUR format, whichever provider produced it.
public record AiCompletion(
        String text,           // [RECORD COMPONENT] the answer
        String provider,       // [RECORD COMPONENT] "mock" or "claude"
        String model,          // [RECORD COMPONENT] which model answered
        int inputTokens,       // [RECORD COMPONENT] tokens we sent (we pay for these)
        int outputTokens,      // [RECORD COMPONENT] tokens it wrote (we pay for these too)
        boolean truncated      // [RECORD COMPONENT] true = the answer hit max_tokens and was cut off
) {
}
