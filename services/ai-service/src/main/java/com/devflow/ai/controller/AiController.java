package com.devflow.ai.controller;

import com.devflow.ai.dto.PromptRequest;
import com.devflow.ai.dto.PromptResponse;
import com.devflow.ai.provider.AiPrompt;
import com.devflow.ai.provider.AiProvider;
import com.devflow.ai.provider.AiTask;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
// [CLASS]
public class AiController {

    // [CONSTANT] A general-purpose system prompt for the playground.
    private static final String PLAYGROUND_SYSTEM =
            "You are a concise assistant for software developers. Answer in plain text.";

    // [FIELD] [BG-STARTUP ①] The INTERFACE type: this class doesn't know (or care) which provider it gets.
    private final AiProvider aiProvider;

    // [CONSTRUCTOR]
    public AiController(AiProvider aiProvider) {
        this.aiProvider = aiProvider;
    }

    // [ANNOTATION] GET /api/ai/provider → which provider is active (any logged-in user).
    @GetMapping("/provider")
    public Map<String, String> provider() {
        // [STATIC METHOD CALL] Map.of(key, value) → {"provider": "mock"}
        return Map.of("provider", aiProvider.name());
    }

    // [ANNOTATION] POST /api/ai/prompt → raw prompt playground (ADMIN only, see SecurityConfig).
    @PostMapping("/prompt")
    public PromptResponse prompt(@Valid @RequestBody PromptRequest request) {
        // [LOCAL VARIABLE] + [CONSTRUCTOR CALL] Build our provider-neutral prompt, with a small answer cap.
        AiPrompt prompt = new AiPrompt(PLAYGROUND_SYSTEM, request.prompt(), 512, AiTask.GENERAL);
        return PromptResponse.from(aiProvider.complete(prompt));
    }
}
