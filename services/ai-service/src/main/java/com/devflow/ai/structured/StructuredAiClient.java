package com.devflow.ai.structured;

import com.devflow.ai.provider.AiCompletion;
import com.devflow.ai.provider.AiPrompt;
import com.devflow.ai.provider.AiProvider;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import com.devflow.ai.config.AiProperties;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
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
    private final StringRedisTemplate redis;
    private final Duration cacheTtl;

    // [CONSTRUCTOR]
    public StructuredAiClient(AiProvider aiProvider, JsonMapper jsonMapper, Validator validator, StringRedisTemplate redis, AiProperties properties) {
        this.aiProvider = aiProvider;
        this.jsonMapper = jsonMapper;
        this.validator = validator;
        this.redis = redis;
        this.cacheTtl = properties.cache().ttl();
    }

    // [METHOD] A GENERIC METHOD: the <T> before the return type declares the method's own type parameter.
    //   [PARAMETER] type: the Class OBJECT for T (e.g. ReviewResult.class); Jackson needs it to build T.
    //   [PARAMETER] extraCheck: rules the annotations can't express. Pass  v -> {}  for "none".
    public <T> StructuredResult<T> complete(AiPrompt prompt, Class<T> type, Consumer<T> extraCheck) {
        // ---- 0. The cache ----
        String key = cacheKey(prompt, type);
        T cached = readCache(key, type);
        if (cached != null) {
            // attempts = 0 and tokens = 0 → "served from the cache, cost nothing".
            return new StructuredResult<>(cached, aiProvider.name(), "cached", 0, 0, 0);
        }

        // ---- Attempt 1 ----
        AiCompletion first = aiProvider.complete(prompt);
        try {
            T value = parseAndValidate(first.text(), type, extraCheck);
            writeCache(key, value);
            return new StructuredResult<>(value, first.provider(), first.model(),
                    first.inputTokens(), first.outputTokens(), 1);
        } catch (InvalidAiOutputException problem) {
            log.warn("{} attempt 1 invalid: {}", type.getSimpleName(), problem.getMessage());
        }

        // ---- Attempt 2: the repair retry ----
        AiPrompt repair = prompt.withAppendedUserMessage(
                "Your previous answer was not valid. Reply again with ONLY the JSON object, "
                        + "exactly matching the required shape.");
        AiCompletion second = aiProvider.complete(repair);
        T value = parseAndValidate(second.text(), type, extraCheck);
        writeCache(key, value);    // store under the ORIGINAL key: the next identical request is a hit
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

    // [METHOD] Everything that affects the answer goes into the hash. Change any of it → a different key.
    private String cacheKey(AiPrompt prompt, Class<?> type) {
        String material = aiProvider.name() + "\n" + type.getName() + "\n" + prompt.maxTokens() + "\n"
                + prompt.system() + "\n" + prompt.userMessage();
        try {
            // [LOCAL VARIABLE] SHA-256: any input → a fixed 32-byte fingerprint (a tiny change → a completely different hash).
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(material.getBytes(StandardCharsets.UTF_8));
            // [STATIC METHOD CALL] HexFormat.of().formatHex(bytes) → 64 hex characters.
            return "ai-result:" + type.getSimpleName() + ":" + HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // Every Java runtime must support SHA-256, so this can't really happen.
            throw new IllegalStateException(e);
        }
    }

    // [METHOD] [BG-REQUEST ①] Redis GET + JSON → T. Any problem → null (treated as a miss).
    private <T> T readCache(String key, Class<T> type) {
        try {
            String json = redis.opsForValue().get(key);
            return json == null ? null : jsonMapper.readValue(json, type);
        } catch (RuntimeException ex) {
            log.warn("AI result cache read failed: {}", ex.getMessage());
            return null;
        }
    }

    // [METHOD] [BG-REQUEST ②] T → JSON + Redis SET with an expiry. Failures are logged, never thrown.
    private void writeCache(String key, Object value) {
        try {
            redis.opsForValue().set(key, jsonMapper.writeValueAsString(value), cacheTtl);
        } catch (RuntimeException ex) {
            log.warn("AI result cache write failed: {}", ex.getMessage());
        }
    }
}
