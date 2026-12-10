package com.devflow.ai.pr;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// [RECORD] { "title": "...", "diff": "diff --git ..." }
public record PrSummaryRequest(
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,     // [RECORD COMPONENT] optional

        @NotBlank(message = "Diff is required")
        @Size(max = 100_000, message = "Diff must be at most 100000 characters")
        String diff       // [RECORD COMPONENT]
) {
}
