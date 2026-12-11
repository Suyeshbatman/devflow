package com.devflow.ai.outbox;

import org.springframework.stereotype.Component;
// Propagation: an ENUM controlling how a @Transactional method relates to an existing transaction.
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OutboxWriter {

    private final OutboxEventRepository repository;
    private final JsonMapper jsonMapper;

    public OutboxWriter(OutboxEventRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    // [ANNOTATION] [BG-REQUEST ①] MANDATORY: join the caller's transaction, or throw if there isn't one.
    @Transactional(propagation = Propagation.MANDATORY)
    // [METHOD]
    public void enqueue(String topic, String key, Object payload) {
        repository.save(new OutboxEvent(topic, key, jsonMapper.writeValueAsString(payload)));
    }
}
