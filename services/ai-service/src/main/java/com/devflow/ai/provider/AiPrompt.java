package com.devflow.ai.provider;

// [RECORD] What we ask: the standing instructions + the user's content + an answer-length cap.
//   Our OWN type: the rest of the app never sees Claude's JSON format.
public record AiPrompt(
        String system,         // [RECORD COMPONENT] the system prompt (role, rules, output format)
        String userMessage,    // [RECORD COMPONENT] the actual question/content
        int maxTokens          // [RECORD COMPONENT] the maximum answer length
) {
}
