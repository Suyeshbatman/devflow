package com.devflow.ai.provider;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty(name = "devflow.ai.provider", havingValue = "mock", matchIfMissing = true)
public class MockAiProvider implements AiProvider {

    // [FIELD]
    private final JsonMapper jsonMapper;

    // [CONSTRUCTOR]
    public MockAiProvider(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public AiCompletion complete(AiPrompt prompt) {
        // [LOCAL VARIABLE] A SWITCH EXPRESSION on the task enum → the fake answer text.
        String text = switch (prompt.task()) {
            case CODE_REVIEW -> fakeReview(prompt.userMessage());
            case PR_CHUNK_NOTES -> MockPrSummarizer.notes(prompt.userMessage());
            case PR_SUMMARY -> jsonMapper.writeValueAsString(MockPrSummarizer.summarize(prompt.userMessage()));
            case GENERAL -> echo(prompt.userMessage());
        };
        return new AiCompletion(text, name(), "mock-model",
                estimateTokens(prompt.system()) + estimateTokens(prompt.userMessage()),
                estimateTokens(text), false);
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