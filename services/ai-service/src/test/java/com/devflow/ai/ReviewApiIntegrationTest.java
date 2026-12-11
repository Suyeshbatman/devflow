package com.devflow.ai;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class ReviewApiIntegrationTest extends AiIntegrationTestBase {

    // [METHOD] POST /api/ai/review as a fresh DEVELOPER (a fresh user = a fresh rate-limit counter).
    private MvcTestResult review(String code) {
        String token = tokens.forUser(UUID.randomUUID(), "DEVELOPER");
        return mvc.post().uri("/api/ai/review")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("language", "java", "code", code)))
                .exchange();
    }

    // [STATIC METHOD] A comment that makes every test's input (and so its cache key) unique.
    private static String unique() {
        return "\n// test " + UUID.randomUUID();
    }

    @Test
        // [METHOD] The sample file → 6 issues, the most severe first, the right line numbers.
    void reviewsTheSampleFile() throws Exception {
        // Tests run from the module folder, so this relative path works. readString = the whole file as text.
        String code = Files.readString(Path.of("requests/samples/UserDao.java")) + unique();

        MvcTestResult result = review(code);

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.attempts").isEqualTo(1);
        assertThat(result).bodyJson().extractingPath("$.review.issues").asArray().hasSize(6);
        assertThat(result).bodyJson().extractingPath("$.review.issues[0].severity").isEqualTo("CRITICAL");
        assertThat(result).bodyJson().extractingPath("$.review.issues[0].line").isEqualTo(6);
    }

    @Test
        // [METHOD] The second identical request is served from Redis: attempts 0, tokens 0, model "cached".
    void identicalRequestIsServedFromCache() {
        String code = "int x = 1;" + unique();

        assertThat(review(code)).bodyJson().extractingPath("$.attempts").isEqualTo(1);

        MvcTestResult second = review(code);
        assertThat(second).bodyJson().extractingPath("$.attempts").isEqualTo(0);
        assertThat(second).bodyJson().extractingPath("$.model").isEqualTo("cached");
        assertThat(second).bodyJson().extractingPath("$.inputTokens").isEqualTo(0);
    }

    @Test
        // [METHOD] A broken first answer → the repair retry → success on attempt 2.
    void invalidFirstAnswerIsRepaired() {
        assertThat(review("// MOCK_INVALID_JSON" + unique()))
                .bodyJson().extractingPath("$.attempts").isEqualTo(2);
    }

    @Test
        // [METHOD] Broken every time → 502 "Invalid AI output".
    void invalidAnswerTwiceIsBadGateway() {
        MvcTestResult result = review("// MOCK_ALWAYS_INVALID" + unique());

        assertThat(result).hasStatus(HttpStatus.BAD_GATEWAY);
        assertThat(result).bodyJson().extractingPath("$.title").isEqualTo("Invalid AI output");
    }

    @Test
    void reviewRequiresAToken() {
        assertThat(mvc.post().uri("/api/ai/review")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("language", "java", "code", "int x;")))
                .exchange())
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
