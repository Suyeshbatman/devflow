package com.devflow.ai.provider;

import java.time.Duration;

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
    private final Duration retryAfter;

    // [CONSTRUCTOR] The original 3-argument form (no hint).
    public AiProviderException(Kind kind, String message, Throwable cause) {
        this(kind, message, cause, null);
    }

    // [CONSTRUCTOR] CONSTRUCTOR CHAINING : NEW: with a Retry-After hint. "this(...)" calls the OTHER constructor of this class.
    public AiProviderException(Kind kind, String message, Throwable cause, Duration retryAfter) {
        super(message, cause);
        this.kind = kind;
        this.retryAfter = retryAfter;
    }

    // [METHOD]
    public Kind kind() {
        return kind;
    }
    public Duration retryAfter(){
        return retryAfter;
    }
}
