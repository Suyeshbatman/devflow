package com.devflow.ai.pr;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PrSummaryResult(
        @NotBlank @Size(max = 1500) String summary,
        @NotNull RiskLevel riskLevel,
        // TYPE-USE annotation: "@NotBlank String" = every reason must be non-blank.
        @NotNull @Size(min = 1, max = 5) List<@NotBlank String> riskReasons,
        @NotNull @Size(max = 10) List<@NotBlank String> changes,
        @NotNull @Size(max = 10) List<@NotBlank String> testingChecklist
) {
    // [ENUM]
    public enum RiskLevel { LOW, MEDIUM, HIGH }
}
