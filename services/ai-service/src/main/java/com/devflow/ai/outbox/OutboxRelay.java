package com.devflow.ai.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
// @Scheduled: an ANNOTATION. Run this method repeatedly on a background thread.
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
// TransactionTemplate: a CLASS for running code inside a transaction defined IN CODE.
import org.springframework.transaction.support.TransactionTemplate;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final int BATCH_SIZE = 50;

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;

    // [CONSTRUCTOR] [BG-STARTUP ①]
    public OutboxRelay(OutboxEventRepository repository, KafkaTemplate<String, String> kafkaTemplate,
                       TransactionTemplate transactionTemplate) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.transactionTemplate = transactionTemplate;
    }

    // [ANNOTATION] [BG-THREAD ②] fixedDelay: wait this long AFTER each run finishes, then run again.
    @Scheduled(fixedDelayString = "${outbox.poll-interval-ms:500}")
    // [METHOD]
    public void publishPending() {
        // [METHOD CALL] + [LAMBDA] [BG-THREAD ③] Everything inside runs in ONE transaction.
        transactionTemplate.executeWithoutResult(status -> {
            List<OutboxEvent> batch = repository.lockNextBatch(BATCH_SIZE);
            for (OutboxEvent event : batch) {
                try {
                    // .get(5, SECONDS): WAIT for Kafka's acknowledgment, so "published" really means published.
                    kafkaTemplate.send(event.getTopic(), event.getMessageKey(), event.getPayload())
                            .get(5, TimeUnit.SECONDS);
                    event.markPublished();      // dirty checking → UPDATE at commit
                } catch (Exception ex) {
                    if (ex instanceof InterruptedException) {
                        Thread.currentThread().interrupt();
                    }
                    log.warn("Outbox publish failed for event {} (topic {}); will retry: {}",
                            event.getId(), event.getTopic(), ex.getMessage());
                    break;     // stop here: this event and the later ones stay unpublished
                }
            }
            if (!batch.isEmpty()) {
                log.debug("Outbox relay processed a batch of {}", batch.size());
            }
        });
    }
}