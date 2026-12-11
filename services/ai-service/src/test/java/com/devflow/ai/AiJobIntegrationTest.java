package com.devflow.ai;

import com.devflow.ai.outbox.OutboxEvent;
import com.devflow.ai.outbox.OutboxEventRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import static com.devflow.ai.TestSupport.eventually;
import static org.assertj.core.api.Assertions.assertThat;

// [CLASS]
class AiJobIntegrationTest extends AiIntegrationTestBase {

    @Autowired
    private OutboxEventRepository outbox;

    // [METHOD] Submit a PR-summary job for the sample diff; return its id.
    private String submitJob(String token) throws Exception {
        MvcTestResult result = mvc.post().uri("/api/ai/jobs/pr-summary")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("title", "Test PR " + UUID.randomUUID(), "diff", TestSupport.SAMPLE_DIFF)))
                .exchange();

        assertThat(result).hasStatus(HttpStatus.ACCEPTED).containsHeader("Location");
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("QUEUED");
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    @Test
        // [METHOD] [BG-THREAD ①] Submit → outbox → Kafka → worker → result, all asynchronous.
    void jobRunsToCompletionThroughTheOutboxAndKafka() throws Exception {
        String token = tokens.forUser(UUID.randomUUID(), "DEVELOPER");
        String jobId = submitJob(token);

        // Poll the API until the job is finished (the scheduler and consumer threads do the work meanwhile).
        eventually(Duration.ofSeconds(30), () -> {
            MvcTestResult job = mvc.get().uri("/api/ai/jobs/" + jobId)
                    .header("Authorization", "Bearer " + token).exchange();
            assertThat(job).bodyJson().extractingPath("$.status").isEqualTo("SUCCEEDED");
            // The result is the full PrSummaryResponse: our 5 exact file stats + the AI summary.
            assertThat(job).bodyJson().extractingPath("$.result.files").asArray().hasSize(5);
            assertThat(job).bodyJson().extractingPath("$.result.summary.riskLevel").isNotNull();
        });

        // Both outbox rows for this job (requested + completed) end up PUBLISHED.
        eventually(Duration.ofSeconds(10), () ->
                assertThat(outbox.findAll())
                        .filteredOn(e -> e.getPayload().contains(jobId))
                        .hasSize(2)
                        .allSatisfy(e -> assertThat(e.getPublishedAt()).isNotNull()));
    }

    @Test
        // [METHOD] Someone else's job → 404 (not 403).
    void otherUsersCannotSeeTheJob() throws Exception {
        String jobId = submitJob(tokens.forUser(UUID.randomUUID(), "DEVELOPER"));
        String stranger = tokens.forUser(UUID.randomUUID(), "DEVELOPER");

        assertThat(mvc.get().uri("/api/ai/jobs/" + jobId)
                .header("Authorization", "Bearer " + stranger).exchange())
                .hasStatus(HttpStatus.NOT_FOUND);
    }
}