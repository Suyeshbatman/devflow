package com.devflow.ai.provider;

// [INTERFACE] A raw AI implementation, with no retries or other extras.
public interface AiBackend {

    // [METHOD] (declared)
    AiCompletion complete(AiPrompt prompt);

    // [METHOD] (declared)
    String name();
}
