package com.devflow.ai.provider;

// [INTERFACE] The ONLY thing the rest of the app knows about "an AI".
//   Mock or Claude, and a different vendor later, all look identical from the outside.
public interface AiProvider {

    // [METHOD] (declared) Send a prompt, get a completion. Implementations throw AiProviderException on failure.
    AiCompletion complete(AiPrompt prompt);

    // [METHOD] (declared) A short name, "mock" or "claude", for logs and responses.
    String name();
}
