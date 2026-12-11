package com.devflow.ai.job;

import com.devflow.ai.pr.PrSummaryRequest;
import com.devflow.ai.review.ReviewRequest;
import com.devflow.ai.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai/jobs")
public class AiJobController {

    private final AiJobService jobService;

    public AiJobController(AiJobService jobService) {
        this.jobService = jobService;
    }

    // [ANNOTATION] POST /api/ai/jobs/pr-summary → 202. The SAME validated request as the synchronous endpoint.
    @PostMapping("/pr-summary")
    public ResponseEntity<AiJobResponse> submitPrSummary(@Valid @RequestBody PrSummaryRequest request,
                                                         @AuthenticationPrincipal Jwt jwt) {
        return accepted(jobService.submit(JobType.PR_SUMMARY, request, CurrentUser.from(jwt)));
    }

    // [ANNOTATION] POST /api/ai/jobs/review → 202.
    @PostMapping("/review")
    public ResponseEntity<AiJobResponse> submitReview(@Valid @RequestBody ReviewRequest request,
                                                      @AuthenticationPrincipal Jwt jwt) {
        return accepted(jobService.submit(JobType.CODE_REVIEW, request, CurrentUser.from(jwt)));
    }

    // [ANNOTATION] GET /api/ai/jobs/{id} → the current state (poll this).
    @GetMapping("/{id}")
    public AiJobResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return jobService.get(id, CurrentUser.from(jwt));
    }

    // [STATIC METHOD] 202 + "Location: /api/ai/jobs/{id}".
    private static ResponseEntity<AiJobResponse> accepted(AiJobResponse job) {
        return ResponseEntity.accepted()
                .location(URI.create("/api/ai/jobs/" + job.id()))
                .body(job);
    }
}
