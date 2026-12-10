package com.devflow.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "devflow.ai")
// [RECORD] All the AI settings. The NESTED record mirrors the nested YAML block "claude:".
public record AiProperties(
        String provider,      // [RECORD COMPONENT] "mock" or "claude"
        Claude claude         // [RECORD COMPONENT] the nested settings
) {
    // [RECORD] devflow.ai.claude.*  (YAML's "api-key" → apiKey, "max-tokens" → maxTokens, and so on)
    public record Claude(
            String apiKey,
            String baseUrl,
            String apiVersion,
            String model,
            int maxTokens,
            Duration timeout
    ) {
        // [METHOD] The secret must NEVER be printed. Records generate a toString() that includes
        //   EVERY field, so we override it to hide the key (in case anything ever logs this object).
        @Override
        public String toString() {
            return "Claude[baseUrl=" + baseUrl + ", model=" + model + ", apiKey=****]";
        }
    }
}
