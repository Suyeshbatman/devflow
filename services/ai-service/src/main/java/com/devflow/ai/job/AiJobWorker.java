package com.devflow.ai.job;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class AiJobWorker {

    private static final Logger log = LoggerFactory.getLogger(AiJobWorker.class);

    private final JsonMapper jsonMapper;
    private final AiJobExecutor executor;

    public AiJobWorker(JsonMapper jsonMapper, AiJobExecutor executor) {
        this.jsonMapper = jsonMapper;
        this.executor = executor;
    }

    // [ANNOTATION] [BG-STARTUP ①] / [BG-THREAD ②] Group "ai-job-worker", from application.yaml.
    @KafkaListener(topics = AiTopics.JOB_REQUESTED)
    // [METHOD]
    public void onJobRequested(ConsumerRecord<String, String> record) {
        JobRequestedEvent event;
        try {
            event = jsonMapper.readValue(record.value(), JobRequestedEvent.class);
        } catch (JacksonException ex) {
            log.warn("Skipping unreadable job message at offset {}", record.offset());
            return;
        }
        log.info("Received job {} (partition {} offset {})", event.jobId(), record.partition(), record.offset());
        executor.execute(event.jobId());
    }
}
