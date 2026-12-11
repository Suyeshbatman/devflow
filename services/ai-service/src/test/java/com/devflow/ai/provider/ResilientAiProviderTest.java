package com.devflow.ai.provider;

import com.devflow.ai.config.AiProperties;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResilientAiProviderTest {

    // [CLASS] A NESTED test double: returns or throws the scripted outcomes, in order, and counts its calls.
    //   "static" = it doesn't need the outer test object.
    private static final class ScriptedBackend implements AiBackend {
        // [FIELD] Deque (a "double-ended queue"); poll() takes the next item from the front.
        private final Deque<Object> script;
        int calls = 0;

        ScriptedBackend(Object... outcomes) {
            this.script = new ArrayDeque<>(List.of(outcomes));
        }

        @Override
        public AiCompletion complete(AiPrompt prompt) {
            calls++;
            Object next = script.poll();
            // PATTERN MATCHING for instanceof (Java 16+): check the type AND name it "ex" in one step.
            if (next instanceof RuntimeException ex) {
                throw ex;
            }
            return (AiCompletion) next;
        }

        @Override
        public String name() {
            return "scripted";
        }
    }

    // [CONSTANT]s
    private static final AiPrompt PROMPT = new AiPrompt("system", "hello", 100, AiTask.GENERAL);
    private static final AiCompletion OK = new AiCompletion("ok", "scripted", "m", 1, 1, false);

    // [STATIC METHOD] Real logic, tiny delays: at most 3 attempts, 1 ms first wait, never more than 5 ms.
    private static ResilientAiProvider wrap(AiBackend backend) {
        AiProperties props = new AiProperties("mock", null,
                new AiProperties.Retry(3, Duration.ofMillis(1), Duration.ofMillis(5)), null, null);
        return new ResilientAiProvider(backend, props);
    }

    private static AiProviderException error(AiProviderException.Kind kind) {
        return new AiProviderException(kind, kind.name(), null);
    }

    @Test
    void retriesWhenUnavailableAndThenSucceeds() {
        ScriptedBackend backend = new ScriptedBackend(error(AiProviderException.Kind.UNAVAILABLE), OK);

        assertThat(wrap(backend).complete(PROMPT).text()).isEqualTo("ok");
        assertThat(backend.calls).isEqualTo(2);
    }

    @Test
    void doesNotRetryRejectedRequests() {
        ScriptedBackend backend = new ScriptedBackend(error(AiProviderException.Kind.REJECTED), OK);

        assertThatThrownBy(() -> wrap(backend).complete(PROMPT)).isInstanceOf(AiProviderException.class);
        assertThat(backend.calls).isEqualTo(1);     // no second attempt
    }

    @Test
    void doesNotRetryTimeouts() {
        ScriptedBackend backend = new ScriptedBackend(error(AiProviderException.Kind.TIMEOUT), OK);

        assertThatThrownBy(() -> wrap(backend).complete(PROMPT)).isInstanceOf(AiProviderException.class);
        assertThat(backend.calls).isEqualTo(1);
    }

    @Test
    void givesUpAfterMaxAttempts() {
        ScriptedBackend backend = new ScriptedBackend(
                error(AiProviderException.Kind.UNAVAILABLE),
                error(AiProviderException.Kind.UNAVAILABLE),
                error(AiProviderException.Kind.UNAVAILABLE),
                OK);    // never reached

        assertThatThrownBy(() -> wrap(backend).complete(PROMPT))
                .isInstanceOfSatisfying(AiProviderException.class,
                        ex -> assertThat(ex.kind()).isEqualTo(AiProviderException.Kind.UNAVAILABLE));
        assertThat(backend.calls).isEqualTo(3);
    }

    @Test
        // [METHOD] The server says "wait 10 seconds", but maxDelay (5 ms) caps it, so the test finishes in milliseconds.
    void retryAfterIsCappedByMaxDelay() {
        ScriptedBackend backend = new ScriptedBackend(
                new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "slow down", null, Duration.ofSeconds(10)),
                OK);

        long start = System.nanoTime();
        wrap(backend).complete(PROMPT);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        assertThat(elapsedMs).isLessThan(1000);
        assertThat(backend.calls).isEqualTo(2);
    }
}
