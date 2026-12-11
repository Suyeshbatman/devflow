package com.devflow.ai.provider;

import com.devflow.ai.config.AiProperties;
import com.devflow.ai.config.ClaudeClientConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
// MockRestServiceServer: a CLASS that intercepts RestClient requests and answers them from a script.
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import java.time.Duration;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
// Request MATCHERS (what the request must look like) and response CREATORS (what to answer).
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ClaudeAiBackendTest {

    private static final String URL = "https://api.anthropic.com/v1/messages";
    // The caller asks for 1000 tokens, but the configured ceiling is 256: the request must say 256.
    private static final AiPrompt PROMPT = new AiPrompt("Be brief.", "Say hello", 1000, AiTask.GENERAL);

    private MockRestServiceServer server;
    private ClaudeAiBackend backend;

    // [STATIC METHOD] Settings for the tests.
    private static AiProperties props(String apiKey) {
        return new AiProperties("claude",
                new AiProperties.Claude(apiKey, "https://api.anthropic.com", "2023-06-01",
                        "claude-haiku-5-5", 256, Duration.ofSeconds(5)),
                null, null, null);
    }

    @BeforeEach
    void setUp() {
        // [LOCAL VARIABLE] A builder configured like ClaudeClientConfig (the base URL + the default headers).
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.anthropic.com")
                .defaultHeader("x-api-key", "test-key")
                .defaultHeader("anthropic-version", "2023-06-01");
        // [STATIC METHOD CALL] [BG-REQUEST ①] Bind the fake server BEFORE building the client.
        server = MockRestServiceServer.bindTo(builder).build();
        backend = new ClaudeAiBackend(builder.build(), props("test-key"));
    }

    @Test
        // [METHOD] What we SEND, and how we READ a successful answer.
    void sendsTheRightRequestAndMapsTheResponse() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-api-key", "test-key"))
                .andExpect(header("anthropic-version", "2023-06-01"))
                .andExpect(jsonPath("$.model").value("claude-haiku-5-5"))
                .andExpect(jsonPath("$.max_tokens").value(256))          // capped, and snake_case
                .andExpect(jsonPath("$.system").value("Be brief."))
                .andExpect(jsonPath("$.messages[0].role").value("user"))
                .andExpect(jsonPath("$.messages[0].content").value("Say hello"))
                .andRespond(withSuccess("""
                        {"id":"msg_1","type":"message","role":"assistant","model":"claude-haiku-5-5",
                         "content":[{"type":"text","text":"Hello "},{"type":"text","text":"world"}],
                         "stop_reason":"max_tokens","usage":{"input_tokens":12,"output_tokens":34}}
                        """, MediaType.APPLICATION_JSON));

        AiCompletion c = backend.complete(PROMPT);

        assertThat(c.text()).isEqualTo("Hello world");      // the blocks joined
        assertThat(c.inputTokens()).isEqualTo(12);
        assertThat(c.outputTokens()).isEqualTo(34);
        assertThat(c.truncated()).isTrue();                  // stop_reason = max_tokens
        assertThat(c.provider()).isEqualTo("claude");
        // [METHOD CALL] verify(): every expected request was actually made.
        server.verify();
    }

    @Test
    void rateLimitIsUnavailableWithRetryAfter() {
        server.expect(requestTo(URL))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("retry-after", "7"));

        assertThatThrownBy(() -> backend.complete(PROMPT))
                .isInstanceOfSatisfying(AiProviderException.class, ex -> {
                    assertThat(ex.kind()).isEqualTo(AiProviderException.Kind.UNAVAILABLE);
                    assertThat(ex.retryAfter()).isEqualTo(Duration.ofSeconds(7));
                });
    }

    @Test
    void badKeyIsRejected() {
        server.expect(requestTo(URL)).andRespond(withUnauthorizedRequest());

        assertThatThrownBy(() -> backend.complete(PROMPT))
                .isInstanceOfSatisfying(AiProviderException.class,
                        ex -> assertThat(ex.kind()).isEqualTo(AiProviderException.Kind.REJECTED));
    }

    @Test
        // [METHOD] 529 isn't a standard HTTP code; HttpStatusCode.valueOf builds it anyway.
    void overloadedIsUnavailable() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatusCode.valueOf(529)));

        assertThatThrownBy(() -> backend.complete(PROMPT))
                .isInstanceOfSatisfying(AiProviderException.class,
                        ex -> assertThat(ex.kind()).isEqualTo(AiProviderException.Kind.UNAVAILABLE));
    }

    @Test
        // [METHOD] Fail fast: Claude mode with a blank key refuses to build the client.
    void configRefusesToStartWithoutAKey() {
        assertThatThrownBy(() -> new ClaudeClientConfig().claudeRestClient(RestClient.builder(), props(" ")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ANTHROPIC_API_KEY");
    }
}