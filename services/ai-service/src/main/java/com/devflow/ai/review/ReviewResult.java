package com.devflow.ai.review;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

// [RECORD] A validated code review. These annotations are checked on the AI's OUTPUT, not on user input.
public record ReviewResult(
        @NotBlank @Size(max = 1000)
        String summary,

        // Integer (a wrapper), so a MISSING score is null, which @NotNull catches.
        @NotNull @Min(1) @Max(10)
        Integer score,

        // @Valid → also validate each Issue inside the list.
        @NotNull @Size(max = 20) @Valid
        List<Issue> issues
) {
    // [ENUM] Allowed severities, most serious LAST, so the "natural order" sorts from LOW to CRITICAL.
    public enum Severity { LOW, MEDIUM, HIGH, CRITICAL }

    // [ENUM] Allowed categories.
    public enum Category { BUG, SECURITY, PERFORMANCE, STYLE, MAINTAINABILITY }

    // [RECORD] One finding.
    public record Issue(
            @NotNull @Min(1) Integer line,
            @NotNull Severity severity,
            @NotNull Category category,
            @NotBlank @Size(max = 100) String title,
            @NotBlank String explanation,
            @NotBlank String suggestion
    ) {
    }
}
