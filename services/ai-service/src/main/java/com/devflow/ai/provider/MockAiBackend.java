package com.devflow.ai.provider;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "devflow.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockAiBackend implements AiBackend {

    // [FIELD]
    private final JsonMapper jsonMapper;
    // [FIELD] Messages already failed once by MOCK_BUSY_ONCE. ConcurrentHashMap.newKeySet() = a THREAD-SAFE Set.
    private final java.util.Set<String> failedOnce = java.util.concurrent.ConcurrentHashMap.newKeySet();

    // [CONSTRUCTOR]
    public MockAiBackend(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public AiCompletion complete(AiPrompt prompt) {
        String msg = prompt.userMessage();
        // ---- Test switches: simulate a busy provider ----
        // Test switches apply only to CODE_REVIEW / GENERAL prompts, so a DIFF that merely CONTAINS
        // these words (e.g. a diff of this very file) can't trigger them.
        boolean switchesAllowed = prompt.task() == AiTask.CODE_REVIEW || prompt.task() == AiTask.GENERAL;
        if (switchesAllowed && msg.contains("MOCK_BUSY_ALWAYS")) {
            throw new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "Mock provider is busy", null);
        }
        if (switchesAllowed && msg.contains("MOCK_BUSY_ONCE") && failedOnce.add(msg)) {
            throw new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "Mock provider is busy (once)", null);
        }

        String text = switch (prompt.task()) {
            case CODE_REVIEW -> fakeReview(msg);
            case PR_CHUNK_NOTES -> MockPrSummarizer.notes(msg);
            case PR_SUMMARY -> jsonMapper.writeValueAsString(MockPrSummarizer.summarize(msg));
            case GENERAL -> echo(msg);
        };
        return new AiCompletion(text, name(), "mock-model",
                estimateTokens(prompt.system()) + estimateTokens(msg), estimateTokens(text), false);
    }

    // [METHOD] A review answer as JSON text, plus the test switches.
    private String fakeReview(String userMessage) {
        boolean isRepairAttempt = userMessage.contains("Your previous answer was not valid");
        if (userMessage.contains(MockCodeReviewer.FORCE_ALWAYS_INVALID)
                || (userMessage.contains(MockCodeReviewer.FORCE_INVALID_ONCE) && !isRepairAttempt)) {
            // Deliberately broken: chatty text + JSON that's cut off.
            return "Sure! Here is my review: {\"summary\": \"Looks fine\", \"score\": ";
        }
        // [METHOD CALL] Object → JSON text, as a real model would answer.
        return jsonMapper.writeValueAsString(MockCodeReviewer.review(userMessage));
    }

    // [STATIC METHOD] The old echo behavior for GENERAL prompts.
    private static String echo(String userMessage) {
        String preview = userMessage.length() > 80 ? userMessage.substring(0, 80) + "..." : userMessage;
        return "[mock] I received " + userMessage.length() + " characters: \"" + preview + "\"";
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public String name() {
        return "mock";
    }

    // [STATIC METHOD]
    private static int estimateTokens(String text) {
        return text == null ? 0 : Math.max(1, text.length() / 4);
    }
}