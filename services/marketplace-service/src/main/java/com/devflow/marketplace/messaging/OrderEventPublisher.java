package com.devflow.marketplace.messaging;

import com.devflow.marketplace.event.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);
    // [FIELD] Keys are Strings; values are any object (serialized to JSON by JacksonJsonSerializer).
    private final KafkaTemplate<String, Object> kafkaTemplate;

    // [CONSTRUCTOR] Spring Boot auto-configures the KafkaTemplate bean from application.yaml.
    public OrderEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }
    // [ANNOTATION] Called with the OrderPlacedEvent that OrderService raised, but ONLY AFTER the
    //   database transaction COMMITS. If the transaction rolls back (an invalid order, a DB error),
    //   this never runs, so Kafka never hears about an order that doesn't exist.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    // [METHOD] [PARAMETER] event: the object passed to publishEvent(...)
    public void onOrderPlaced(OrderPlacedEvent event){
        // [METHOD CALL] send(topic, key, value): ASYNCHRONOUS. It returns at once with a
        //   CompletableFuture, a "result that will arrive later" (like a JavaScript Promise).
        //   KEY = the order id: every event for the same order lands in the same partition, in order.
        kafkaTemplate.send(KafkaTopics.ORDER_PLACED, event.orderId().toString(), event)
                // [METHOD CALL] whenComplete(...) + [LAMBDA] with 2 PARAMETERs: runs when Kafka answers.
                //   Exactly one of them is non-null: result (success) OR ex (failure).
                .whenComplete((result, ex) -> {
                    if(ex != null){
                        log.error("Failed to publish OrderPlaced for order {}", event.orderId(), ex);
                    }else{
                        log.info("Published OrderPlaced for order {} to partition {} at offset {}",
                                event.orderId(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
