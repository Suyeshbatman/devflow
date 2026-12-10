package com.devflow.ai.provider.claude;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

// [RECORD] The parts of Claude's response we use. Unknown JSON fields are IGNORED (a tolerant reader again).
public record ClaudeResponse(
        String id,
        String model,
        // A LIST of content blocks: an answer can contain several (text, tool calls...). We use the "text" ones.
        List<ContentBlock> content,
        // Why it stopped: "end_turn" = finished; "max_tokens" = cut off at our limit.
        @JsonProperty("stop_reason") String stopReason,
        Usage usage
) {
    // [RECORD]
    public record ContentBlock(String type, String text) {
    }

    // [RECORD] Token counts, which are what you're billed for.
    public record Usage(
            @JsonProperty("input_tokens") int inputTokens,
            @JsonProperty("output_tokens") int outputTokens
    ) {
    }
}
