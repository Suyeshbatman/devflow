package com.devflow.ai.provider;

// @ConditionalOnProperty: an ANNOTATION. "Create this bean ONLY if a setting has a given value."
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
// matchIfMissing = true: ALSO active when the setting is absent → mock by default.
@ConditionalOnProperty(name = "devflow.ai.provider", havingValue = "mock", matchIfMissing = true)
// [CLASS] A fake AI: deterministic, free and instant. Perfect for development and tests.
public class MockAiProvider implements AiProvider {

    // [ANNOTATION] + [METHOD] The implementation of the interface method.
    @Override
    public AiCompletion complete(AiPrompt prompt) {
        // [LOCAL VARIABLE] A predictable answer that shows WHAT it received (handy for debugging).
        String preview = prompt.userMessage().length() > 80
                ? prompt.userMessage().substring(0, 80) + "..."
                : prompt.userMessage();
        String text = "[mock] I received " + prompt.userMessage().length()
                + " characters: \"" + preview + "\"";

        // [CONSTRUCTOR CALL] Rough token estimates (~4 characters per token), so cost fields are never empty.
        return new AiCompletion(text, name(), "mock-model",
                estimateTokens(prompt.system()) + estimateTokens(prompt.userMessage()),
                estimateTokens(text), false);
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public String name() {
        return "mock";
    }

    // [STATIC METHOD] A crude estimate, good enough for a mock: roughly 4 characters per token.
    private static int estimateTokens(String text) {
        return text == null ? 0 : Math.max(1, text.length() / 4);
    }
}
