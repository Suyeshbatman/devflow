package com.devflow.ai.exception;

import com.devflow.ai.job.JobNotFoundException;
import com.devflow.ai.pr.InvalidDiffException;
import com.devflow.ai.provider.AiProviderException;
import com.devflow.ai.ratelimit.RateLimitExceededException;
import com.devflow.ai.structured.InvalidAiOutputException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
// [CLASS]
public class GlobalExceptionHandler {

    // [ANNOTATION] + [METHOD] 400: invalid input.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "One or more fields are invalid");
        problem.setTitle("Validation failed");
        problem.setProperty("errors", errors);
        return problem;
    }

    // [ANNOTATION] + [METHOD] Upstream (AI provider) failures → 502 / 503 / 504.
    @ExceptionHandler(AiProviderException.class)
    public ProblemDetail handleProvider(AiProviderException ex) {
        // [LOCAL VARIABLE] A SWITCH EXPRESSION: each case produces a value (Java 14+).
        HttpStatus status = switch (ex.kind()) {
            case REJECTED -> HttpStatus.BAD_GATEWAY;            // 502
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE; // 503
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;         // 504
        };
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        problem.setTitle("AI provider error");
        return problem;
    }

    // [ANNOTATION] + [METHOD] The AI answered, but its answer failed validation twice → 502.
    @ExceptionHandler(InvalidAiOutputException.class)
    public ProblemDetail handleInvalidOutput(InvalidAiOutputException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "The AI returned an invalid review: " + ex.getMessage());
        problem.setTitle("Invalid AI output");
        return problem;
    }

    // [ANNOTATION] + [METHOD] 400: the input isn't a git diff.
    @ExceptionHandler(InvalidDiffException.class)
    public ProblemDetail handleInvalidDiff(InvalidDiffException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid diff");
        return problem;
    }

    // [ANNOTATION] + [METHOD] 429 Too Many Requests, telling the client when it may try again.
    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleRateLimit(RateLimitExceededException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
        problem.setTitle("Rate limit exceeded");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                // [CONSTANT] HttpHeaders.RETRY_AFTER = "Retry-After"
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.retryAfterSeconds()))
                .body(problem);
    }

    // [ANNOTATION] + [METHOD] 404: the job is missing, or not yours.
    @ExceptionHandler(JobNotFoundException.class)
    public ProblemDetail handleJobNotFound(JobNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("AI job not found");
        return problem;
    }
}