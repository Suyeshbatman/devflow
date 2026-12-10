package com.devflow.ai.provider;

import com.devflow.ai.config.AiProperties;
import com.devflow.ai.provider.claude.ClaudeRequest;
import com.devflow.ai.provider.claude.ClaudeResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "devflow.ai.provider", havingValue = "claude")
// [CLASS] The real thing: calls POST https://api.anthropic.com/v1/messages.
public class ClaudeAiProvider implements AiProvider {

    // [CONSTANT]
    private static final Logger log = LoggerFactory.getLogger(ClaudeAiProvider.class);

    // [FIELD]s
    private final RestClient claudeRestClient;
    private final AiProperties.Claude settings;

    // [CONSTRUCTOR] The RestClient bean from ClaudeClientConfig + the settings.
    public ClaudeAiProvider(RestClient claudeRestClient, AiProperties properties) {
        this.claudeRestClient = claudeRestClient;
        this.settings = properties.claude();
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public AiCompletion complete(AiPrompt prompt) {
        // [LOCAL VARIABLE] + [CONSTRUCTOR CALL] Build Claude's request format from OUR prompt.
        //   Never ask for more than the configured ceiling, whatever the caller requests.
        ClaudeRequest request = new ClaudeRequest(
                settings.model(),
                Math.min(prompt.maxTokens(), settings.maxTokens()),
                prompt.system(),
                List.of(new ClaudeRequest.Message("user", prompt.userMessage())));

        // [LOCAL VARIABLE]
        ClaudeResponse response;
        try {
            // [METHOD CALL] chain [BG-REQUEST ②] A fluent HTTP call:
            response = claudeRestClient.post()              // HTTP method
                    .uri("/v1/messages")                     // appended to the base URL
                    .contentType(MediaType.APPLICATION_JSON) // content-type: application/json
                    .body(request)                           // record → JSON
                    .retrieve()                              // send it; 4xx/5xx → exception
                    .body(ClaudeResponse.class);             // JSON → record
        } catch (RestClientResponseException ex) {
            // Claude ANSWERED with an error status. Note: we log the status, never the key or the headers.
            int status = ex.getStatusCode().value();
            log.warn("Claude API returned {}: {}", status, ex.getResponseBodyAsString());
            // 429 = rate-limited, 529 = overloaded, 5xx = their side broke → "try later".
            AiProviderException.Kind kind = (status == 429 || status >= 500)
                    ? AiProviderException.Kind.UNAVAILABLE
                    : AiProviderException.Kind.REJECTED;
            throw new AiProviderException(kind, "AI provider returned HTTP " + status, ex);
        } catch (ResourceAccessException ex) {
            // No usable answer at all: a timeout, or the network is unreachable.
            throw new AiProviderException(AiProviderException.Kind.TIMEOUT,
                    "AI provider did not respond in time", ex);
        }

        // [LOCAL VARIABLE] Join the text of every "text" block into one answer.
        String text = response.content().stream()
                .filter(block -> "text".equals(block.type()))
                .map(ClaudeResponse.ContentBlock::text)
                .collect(Collectors.joining());

        return new AiCompletion(text, name(), response.model(),
                response.usage().inputTokens(), response.usage().outputTokens(),
                "max_tokens".equals(response.stopReason()));
    }

    // [ANNOTATION] + [METHOD]
    @Override
    public String name() {
        return "claude";
    }
}
