package com.devflow.ai.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import java.net.http.HttpClient;

// This whole configuration only exists in Claude mode.
@Configuration
@ConditionalOnProperty(name = "devflow.ai.provider", havingValue = "claude")
// [CLASS] Builds the HTTP client for the Claude API.
public class ClaudeClientConfig {

    //   [PARAMETER] builder: a RestClient.Builder that Spring Boot pre-configures (JSON converters, etc.).
    @Bean
    public RestClient claudeRestClient(RestClient.Builder builder, AiProperties properties) {
        // [LOCAL VARIABLE] The nested settings.
        AiProperties.Claude claude = properties.claude();

        // FAIL FAST: Claude mode without a key would fail on every request. Refuse to start instead.
        if (claude.apiKey() == null || claude.apiKey().isBlank()) {
            throw new IllegalStateException(
                    "devflow.ai.provider=claude but ANTHROPIC_API_KEY is not set");
        }

        // [LOCAL VARIABLE] Java's HTTP client with a CONNECT timeout (time allowed to open the connection).
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(claude.timeout())
                .build();
        // [LOCAL VARIABLE] + [CONSTRUCTOR CALL] Wrap it for Spring, adding a READ timeout (time allowed for the answer).
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(claude.timeout());

        // [METHOD CALL]s Builder pattern: every request from this client gets these settings automatically.
        return builder
                .baseUrl(claude.baseUrl())                          // "https://api.anthropic.com"
                .defaultHeader("x-api-key", claude.apiKey())        // authentication
                .defaultHeader("anthropic-version", claude.apiVersion())
                .requestFactory(requestFactory)
                .build();
    }
}