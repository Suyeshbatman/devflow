package com.devflow.ai.job;

import com.devflow.ai.outbox.OutboxWriter;
import com.devflow.ai.pr.PrSummaryRequest;
import com.devflow.ai.pr.PrSummaryService;
import com.devflow.ai.review.ReviewRequest;
import com.devflow.ai.review.ReviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;
import java.time.Instant;
import java.util.UUID;

@Component
public class AiJobExecutor {

    private static final Logger log = LoggerFactory.getLogger(AiJobExecutor.class);

    private final AiJobRepository jobRepository;
    private final OutboxWriter outboxWriter;
    private final TransactionTemplate tx;
    private final JsonMapper jsonMapper;
    private final PrSummaryService prSummaryService;
    private final ReviewService reviewService;

    public AiJobExecutor(AiJobRepository jobRepository, OutboxWriter outboxWriter, TransactionTemplate tx,
                         JsonMapper jsonMapper, PrSummaryService prSummaryService, ReviewService reviewService) {
        this.jobRepository = jobRepository;
        this.outboxWriter = outboxWriter;
        this.tx = tx;
        this.jsonMapper = jsonMapper;
        this.prSummaryService = prSummaryService;
        this.reviewService = reviewService;
    }

    // [METHOD] No @Transactional on purpose: this method manages several SHORT transactions itself.
    public void execute(UUID jobId) {
        // ---- 1. Claim (short transaction) ----
        // [METHOD CALL] [BG-THREAD ①] execute(lambda) returns the lambda's value; here, rows updated.
        Integer claimed = tx.execute(status -> jobRepository.claim(jobId));
        if (claimed == null || claimed == 0) {
            log.info("Job {} already claimed or finished; skipping duplicate message", jobId);
            return;
        }

        // ---- 2. Load (short read-only transaction) ----
        AiJob job = tx.execute(status -> jobRepository.findById(jobId).orElseThrow());

        // ---- 3. The AI work: NO transaction open ----
        String resultJson = null;
        String error = null;
        JobStatus outcome;
        try {
            // [LOCAL VARIABLE] A switch expression: rebuild the right request record and call the matching service.
            Object result = switch (job.getType()) {
                case PR_SUMMARY -> prSummaryService.summarize(
                        jsonMapper.readValue(job.getRequestJson(), PrSummaryRequest.class));
                case CODE_REVIEW -> reviewService.review(
                        jsonMapper.readValue(job.getRequestJson(), ReviewRequest.class));
            };
            resultJson = jsonMapper.writeValueAsString(result);
            outcome = JobStatus.SUCCEEDED;
        } catch (RuntimeException ex) {
            // ANY failure (the provider down, invalid AI output, a bad diff...) → FAILED, with the reason.
            log.warn("Job {} failed: {}", jobId, ex.getMessage());
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
            outcome = JobStatus.FAILED;
        }

        // ---- 4. Finish (short transaction): the result + the completion message, together ----
        // Lambdas can only use EFFECTIVELY FINAL variables (never reassigned), so we copy them first.
        final String finalResult = resultJson;
        final String finalError = error;
        final JobStatus finalStatus = outcome;
        tx.executeWithoutResult(status -> {
            AiJob fresh = jobRepository.findById(jobId).orElseThrow();
            fresh.finish(finalStatus, finalResult, finalError);     // dirty checking → UPDATE at commit
            outboxWriter.enqueue(AiTopics.JOB_COMPLETED, fresh.getOwnerId().toString(),
                    new JobCompletedEvent(UUID.randomUUID(), jobId, fresh.getOwnerId(),
                            fresh.getType(), finalStatus, Instant.now()));
        });
        log.info("Job {} finished with status {}", jobId, finalStatus);
    }
}