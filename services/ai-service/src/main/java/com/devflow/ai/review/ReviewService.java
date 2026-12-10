package com.devflow.ai.review;

import com.devflow.ai.provider.AiPrompt;
import com.devflow.ai.provider.AiTask;
import com.devflow.ai.structured.InvalidAiOutputException;
import com.devflow.ai.structured.StructuredAiClient;
import com.devflow.ai.structured.StructuredResult;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class ReviewService {

    // [CONSTANT]
    private static final int MAX_ANSWER_TOKENS = 2048;

    // [FIELD]
    private final StructuredAiClient structuredAi;

    // [CONSTRUCTOR]
    public ReviewService(StructuredAiClient structuredAi) {
        this.structuredAi = structuredAi;
    }

    // [METHOD]
    public ReviewResponse review(ReviewRequest request) {
        int totalLines = NumberedCode.lineCount(request.code());
        AiPrompt prompt = new AiPrompt(
                ReviewPrompts.SYSTEM,
                ReviewPrompts.userMessage(request.language(), request.focus(), NumberedCode.format(request.code())),
                MAX_ANSWER_TOKENS,
                AiTask.CODE_REVIEW);

        // [LOCAL VARIABLE] T = ReviewResult here. The LAMBDA is the review-specific extra check.
        StructuredResult<ReviewResult> result = structuredAi.complete(prompt, ReviewResult.class, review -> {
            for (ReviewResult.Issue issue : review.issues()) {
                if (issue.line() > totalLines) {
                    throw new InvalidAiOutputException("line " + issue.line()
                            + " does not exist (code has " + totalLines + " lines)");
                }
            }
        });

        // Sort: most severe first, then by line (we never trust the model's ordering).
        Comparator<ReviewResult.Issue> order = Comparator
                .comparing(ReviewResult.Issue::severity).reversed()
                .thenComparing(ReviewResult.Issue::line);
        ReviewResult value = result.value();
        List<ReviewResult.Issue> sorted = value.issues().stream().sorted(order).toList();

        return new ReviewResponse(new ReviewResult(value.summary(), value.score(), sorted),
                result.provider(), result.model(), result.inputTokens(), result.outputTokens(), result.attempts());
    }
}