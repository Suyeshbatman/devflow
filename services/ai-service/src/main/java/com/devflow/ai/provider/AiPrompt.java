package com.devflow.ai.provider;

// [RECORD] What we ask: instructions + content + an answer-length cap + the kind of task.
public record AiPrompt(
        String system,         // [RECORD COMPONENT]
        String userMessage,    // [RECORD COMPONENT]
        int maxTokens,         // [RECORD COMPONENT]
        AiTask task            // [RECORD COMPONENT] NEW: Claude ignores it; the mock uses it
) {
    // [METHOD] Returns a COPY with extra text appended to the user message (used by the repair retry).
    //   Records are immutable, so "changing" one means creating a new one.
    public AiPrompt withAppendedUserMessage(String extra) {
        return new AiPrompt(system, userMessage + "\n\n" + extra, maxTokens, task);
    }
}
