package com.devflow.ai.structured;

import com.devflow.ai.provider.AiCompletion;
import com.devflow.ai.provider.AiPrompt;
import com.devflow.ai.provider.AiProvider;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;
import java.util.Set;
// [IMPORT] Consumer<T>: a FUNCTIONAL INTERFACE. "Something that takes a T and returns nothing."
//   Here it means: "an extra check that throws if the value is bad".
import java.util.function.Consumer;

@Component
public class StructuredAiClient {

    // [CONSTANT]
    private static final Logger log = LoggerFactory.getLogger(StructuredAiClient.class);

    // [FIELD]s
    private final AiProvider aiProvider;
    private final JsonMapper jsonMapper;
    private final Validator validator;

    // [CONSTRUCTOR]
    public StructuredAiClient(AiProvider aiProvider, JsonMapper jsonMapper, Validator validator) {
        this.aiProvider = aiProvider;
        this.jsonMapper = jsonMapper;
        this.validator = validator;
    }

    // [METHOD] A GENERIC METHOD: the <T> before the return type declares the method's own type parameter.
    //   [PARAMETER] type: the Class OBJECT for T (e.g. ReviewResult.class); Jackson needs it to build T.
    //   [PARAMETER] extraCheck: rules the annotations can't express. Pass  v -> {}  for "none".
    public <T> StructuredResult<T> complete(AiPrompt prompt, Class<T> type, Consumer<T> extraCheck) {
        // ---- Attempt 1 ----
        AiCompletion first = aiProvider.complete(prompt);
        try {
            T value = parseAndValidate(first.text(), type, extraCheck);
            return new StructuredResult<>(value, first.provider(), first.model(),
                    first.inputTokens(), first.outputTokens(), 1);
        } catch (InvalidAiOutputException problem) {
            log.warn("{} attempt 1 invalid: {}", type.getSimpleName(), problem.getMessage());
        }

        // ---- Attempt 2: the repair retry ----
        //   (We reach this line only if attempt 1 threw; a successful attempt 1 returned above.)
        AiPrompt repair = prompt.withAppendedUserMessage(
                "Your previous answer was not valid. Reply again with ONLY the JSON object, "
                        + "exactly matching the required shape.");
        AiCompletion second = aiProvider.complete(repair);
        // If this throws, the exception goes up to the GlobalExceptionHandler → 502.
        T value = parseAndValidate(second.text(), type, extraCheck);
        return new StructuredResult<>(value, second.provider(), second.model(),
                first.inputTokens() + second.inputTokens(),
                first.outputTokens() + second.outputTokens(), 2);
    }

    // [METHOD] Generic as well: text → a trusted T, or InvalidAiOutputException.
    private <T> T parseAndValidate(String text, Class<T> type, Consumer<T> extraCheck) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new InvalidAiOutputException("no JSON object found in the answer");
        }

        T value;
        try {
            // [METHOD CALL] readValue(json, Class<T>) → an object of type T.
            value = jsonMapper.readValue(text.substring(start, end + 1), type);
        } catch (JacksonException ex) {
            throw new InvalidAiOutputException("not valid JSON for " + type.getSimpleName());
        }

        // [METHOD CALL] [BG-REQUEST ②] Bean Validation on whatever T is.
        Set<ConstraintViolation<T>> violations = validator.validate(value);
        if (!violations.isEmpty()) {
            ConstraintViolation<T> v = violations.iterator().next();
            throw new InvalidAiOutputException(v.getPropertyPath() + " " + v.getMessage());
        }

        // [METHOD CALL] accept(value): run the caller's extra rules (they throw InvalidAiOutputException if broken).
        extraCheck.accept(value);
        return value;
    }
}
