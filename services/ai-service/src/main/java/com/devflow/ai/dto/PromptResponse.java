package com.devflow.ai.dto;

import com.devflow.ai.provider.AiCompletion;

// [RECORD] The response. The token counts are included, so costs stay visible.
public record PromptResponse(String text, String provider, String model,
                             int inputTokens, int outputTokens, boolean truncated) {

    // [STATIC METHOD]
    public static PromptResponse from(AiCompletion c) {
        return new PromptResponse(c.text(), c.provider(), c.model(),
                c.inputTokens(), c.outputTokens(), c.truncated());
    }
}
