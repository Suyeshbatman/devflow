package com.devflow.ai.provider.claude;

// @JsonProperty: a Jackson ANNOTATION that sets the JSON field name.
//   (Jackson 3 kept its annotations in the old "com.fasterxml" package.)
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

// [RECORD] The JSON body for POST /v1/messages, matching Anthropic's field names EXACTLY.
public record ClaudeRequest(
        String model,
        // JSON uses snake_case "max_tokens", Java uses camelCase. @JsonProperty bridges the two.
        @JsonProperty("max_tokens") int maxTokens,
        String system,
        List<Message> messages
) {
    // [RECORD] One conversation turn: {"role": "user", "content": "..."}
    public record Message(String role, String content) {
    }
}
