package com.devflow.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// [RECORD] The body for POST /api/ai/prompt.
public record PromptRequest(
        @NotBlank(message = "Prompt is required")
        // An INPUT size cap: large inputs cost money and time.
        @Size(max = 4000, message = "Prompt must be at most 4000 characters")
        String prompt
) {
}
