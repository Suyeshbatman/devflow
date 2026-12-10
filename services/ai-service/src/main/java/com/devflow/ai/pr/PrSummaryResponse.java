package com.devflow.ai.pr;

import java.util.List;

public record PrSummaryResponse(
        PrSummaryResult summary,    // from the AI (validated)
        List<FileStat> files,       // from Java (exact)
        int totalAdditions,
        int totalDeletions,
        String provider,
        String model,
        int inputTokens,            // all calls together
        int outputTokens,
        int aiCalls,                // map calls + final attempts
        boolean chunked             // true = map-reduce was used
) {
}
