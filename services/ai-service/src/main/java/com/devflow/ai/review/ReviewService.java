package com.devflow.ai.review;

import com.devflow.ai.provider.AiCompletion;
import com.devflow.ai.provider.AiPrompt;
import com.devflow.ai.provider.AiProvider;
import com.devflow.ai.provider.AiTask;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import java.util.Comparator;
import java.util.List;
import java.util.Set;


@Service
public class ReviewService {

    // [CONSTANT]s
    private static final Logger log = LoggerFactory.getLogger(ReviewService.class);
    private static final int MAX_ANSWER_TOKENS = 2048;

    // [FIELD]s [BG-STARTUP ①]
    private final AiProvider aiProvider;
    private final JsonMapper jsonMapper;
    private final Validator validator;

    // [CONSTRUCTOR]
    public ReviewService(AiProvider aiProvider, JsonMapper jsonMapper, Validator validator) {
        this.aiProvider = aiProvider;
        this.jsonMapper = jsonMapper;
        this.validator = validator;
    }

    // [METHOD] The full review flow. No @Transactional here: there's no database in this service.
    public ReviewResponse review(ReviewRequest request) {
        int totalLines = NumberedCode.lineCount(request.code());
        AiPrompt prompt = new AiPrompt(
                ReviewPrompts.SYSTEM,
                ReviewPrompts.userMessage(request.language(), request.focus(), NumberedCode.format(request.code())),
                MAX_ANSWER_TOKENS,
                AiTask.CODE_REVIEW);

        // ---- Attempt 1 ----
        AiCompletion first = aiProvider.complete(prompt);
        try {
            return toResponse(parseAndValidate(first.text(), totalLines), first, null, 1);
        } catch (InvalidAiOutputException firstProblem) {
            log.warn("AI review attempt 1 invalid: {}", firstProblem.getMessage());

            // ---- Attempt 2: the REPAIR retry. Same prompt + what went wrong. ----
            AiPrompt repair = prompt.withAppendedUserMessage(
                    "Your previous answer was not valid: " + firstProblem.getMessage()
                            + ". Reply again with ONLY the JSON object, exactly matching the required shape.");
            AiCompletion second = aiProvider.complete(repair);
            // If THIS one is invalid too, the exception propagates → the handler → 502.
            return toResponse(parseAndValidate(second.text(), totalLines), second, first, 2);
        }
    }

    // [METHOD] AI text → a trusted ReviewResult, or InvalidAiOutputException.
    private ReviewResult parseAndValidate(String text, int totalLines) {
        // 1. Extract the JSON object, tolerating stray text or ```json fences around it.
        String json = extractJsonObject(text);

        // 2. Parse it. Unknown enum values ("SEVERE"), wrong types and broken syntax all fail here.
        ReviewResult result;
        try {
            result = jsonMapper.readValue(json, ReviewResult.class);
        } catch (JacksonException ex) {
            throw new InvalidAiOutputException("not valid JSON for the review shape");
        }

        // 3. [METHOD CALL] [BG-REQUEST ②] Run the @NotNull/@Min/@Size... rules declared on ReviewResult.
        Set<ConstraintViolation<ReviewResult>> violations = validator.validate(result);
        if (!violations.isEmpty()) {
            // [LOCAL VARIABLE] Report the first problem, e.g. "issues[0].line must be greater than or equal to 1".
            ConstraintViolation<ReviewResult> v = violations.iterator().next();
            throw new InvalidAiOutputException(v.getPropertyPath() + " " + v.getMessage());
        }

        // 4. A rule the annotations can't express: the line must exist in THIS code.
        for (ReviewResult.Issue issue : result.issues()) {
            if (issue.line() > totalLines) {
                throw new InvalidAiOutputException("line " + issue.line() + " does not exist (code has " + totalLines + " lines)");
            }
        }
        return result;
    }

    // [STATIC METHOD] Take the text from the first "{" to the last "}".
    private static String extractJsonObject(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new InvalidAiOutputException("no JSON object found in the answer");
        }
        return text.substring(start, end + 1);
    }

    // [METHOD] Build the API response: sort the issues, sum the tokens over the attempts.
    //   [PARAMETER] earlier: the failed first attempt, or null if the first one succeeded.
    private ReviewResponse toResponse(ReviewResult result, AiCompletion last, AiCompletion earlier, int attempts) {
        // [LOCAL VARIABLE] A COMPARATOR: rules for sorting.
        //   Severity, reversed (CRITICAL first), then by line number.
        Comparator<ReviewResult.Issue> order = Comparator
                .comparing(ReviewResult.Issue::severity).reversed()
                .thenComparing(ReviewResult.Issue::line);
        // We never trust the model's ordering either.
        List<ReviewResult.Issue> sorted = result.issues().stream().sorted(order).toList();
        ReviewResult ordered = new ReviewResult(result.summary(), result.score(), sorted);

        int in = last.inputTokens() + (earlier == null ? 0 : earlier.inputTokens());
        int out = last.outputTokens() + (earlier == null ? 0 : earlier.outputTokens());
        return new ReviewResponse(ordered, last.provider(), last.model(), in, out, attempts);
    }
}
