package com.devflow.ai.provider;

// [CLASS] "The AI provider failed." The KIND decides which HTTP status our API returns.
public class AiProviderException extends RuntimeException {

    // [ENUM] A NESTED enum: the categories of upstream failure.
    public enum Kind {
        REJECTED,      // [CONSTANT] the provider refused the request (bad key, bad input) → 502
        UNAVAILABLE,   // [CONSTANT] rate-limited or overloaded, try later → 503
        TIMEOUT        // [CONSTANT] no answer in time → 504
    }

    // [FIELD]
    private final Kind kind;

    // [CONSTRUCTOR]
    public AiProviderException(Kind kind, String message, Throwable cause) {
        super(message, cause);     // Keep the original exception as the CAUSE, for the logs.
        this.kind = kind;
    }

    // [METHOD]
    public Kind kind() {
        return kind;
    }
}
