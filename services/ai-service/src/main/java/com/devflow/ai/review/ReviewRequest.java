package com.devflow.ai.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// [RECORD] { "language": "java", "code": "...", "focus": "security" }
public record ReviewRequest(
        @NotBlank(message = "Language is required")
        @Size(max = 30, message = "Language must be at most 30 characters")
        String language,      // [RECORD COMPONENT] e.g. java, typescript, python

        @NotBlank(message = "Code is required")
        // About 20,000 characters is roughly 500 lines of code: enough for one file, bounded cost.
        @Size(max = 20000, message = "Code must be at most 20000 characters")
        String code,          // [RECORD COMPONENT]

        @Size(max = 200, message = "Focus must be at most 200 characters")
        String focus          // [RECORD COMPONENT] optional
) {
}
