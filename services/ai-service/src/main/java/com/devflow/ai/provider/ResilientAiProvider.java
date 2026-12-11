package com.devflow.ai.provider;

import com.devflow.ai.config.AiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

// No condition: this wrapper ALWAYS exists, around whichever backend is active.
@Component
// [CLASS] The decorator: an AiProvider that adds retries to an AiBackend.
public class ResilientAiProvider implements AiProvider {

    // [CONSTANT]
    private static final Logger log = LoggerFactory.getLogger(ResilientAiProvider.class);

    // [FIELD]s
    private final AiBackend backend;
    private final AiProperties.Retry retry;

    // [CONSTRUCTOR] [BG-STARTUP ②] Spring injects the ONE AiBackend (mock or Claude).
    public ResilientAiProvider(AiBackend backend, AiProperties properties) {
        this.backend = backend;
        this.retry = properties.retry();
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public AiCompletion complete(AiPrompt prompt) {
        // [LOCAL VARIABLE] The base delay before jitter; it doubles after each failure.
        Duration delay = retry.initialDelay();

        // A loop with no end condition; it exits through "return" (success) or "throw" (give up).
        for (int attempt = 1; ; attempt++) {
            try {
                return backend.complete(prompt);
            } catch (AiProviderException ex) {
                boolean retryable = ex.kind() == AiProviderException.Kind.UNAVAILABLE;
                if (!retryable || attempt >= retry.maxAttempts()) {
                    throw ex;     // permanent, a timeout, or out of attempts → let the caller see it
                }

                // [LOCAL VARIABLE] Prefer the server's hint; otherwise our backoff with jitter. Cap it either way.
                Duration wait = ex.retryAfter() != null ? ex.retryAfter() : withJitter(delay);
                if (wait.compareTo(retry.maxDelay()) > 0) {
                    wait = retry.maxDelay();
                }
                log.warn("AI backend '{}' unavailable (attempt {}/{}), retrying in {} ms",
                        backend.name(), attempt, retry.maxAttempts(), wait.toMillis());

                sleep(wait);
                // Exponential growth: 1s → 2s → 4s ... never above maxDelay.
                Duration doubled = delay.multipliedBy(2);
                delay = doubled.compareTo(retry.maxDelay()) > 0 ? retry.maxDelay() : doubled;
            }
        }
    }

    // [ANNOTATION] + [METHOD] Report the BACKEND's name ("mock"/"claude"), not "resilient".
    @Override
    public String name() {
        return backend.name();
    }

    // [STATIC METHOD] "Equal jitter": half the delay is fixed, the other half is random.
    //   1000 ms → anywhere from 500 to 1000 ms, so clients that failed together retry at different moments.
    private static Duration withJitter(Duration delay) {
        long half = delay.toMillis() / 2;
        return Duration.ofMillis(half + ThreadLocalRandom.current().nextLong(half + 1));
    }

    // [STATIC METHOD] Thread.sleep throws the CHECKED InterruptedException, so we handle it here.
    private static void sleep(Duration d) {
        try {
            Thread.sleep(d.toMillis());
        } catch (InterruptedException e) {
            // Someone asked this thread to stop: restore that flag, and give up the retry.
            Thread.currentThread().interrupt();
            throw new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "Interrupted while waiting to retry", e);
        }
    }
}
