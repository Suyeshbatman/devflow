package com.devflow.analytics.messaging;

import com.devflow.analytics.event.InvalidEventException;
import com.devflow.analytics.event.OrderPlacedEvent;
import com.devflow.analytics.service.SalesStatsService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import com.devflow.analytics.cache.StatsCacheEvictor;

@Component
// [CLASS] The entry point for OrderPlaced events. It stays thin: parse → validate → delegate.
public class OrderPlacedListener {
    // [CONSTANT]
    private static final Logger log = LoggerFactory.getLogger(OrderPlacedListener.class);
    // FIELDS
    private final JsonMapper jsonMapper;
    private final SalesStatsService statsService;
    private final StatsCacheEvictor cacheEvictor;
    //CONSTRUCTOR
    public OrderPlacedListener(JsonMapper jsonMapper, SalesStatsService statsService, StatsCacheEvictor cacheEvictor){
        this.jsonMapper = jsonMapper;
        this.statsService = statsService;
        this.cacheEvictor = cacheEvictor;
    }

    // [ANNOTATION] Subscribe to the topic. The group id comes from application.yaml (analytics-service).
    //   Spring runs a background thread that POLLS Kafka and calls this method once per record.
    //   If this method throws, the DefaultErrorHandler (KafkaConsumerConfig) decides: retry, or DLT.
    //   When it returns normally, the offset is committed: "done, don't send it again".
    @KafkaListener(topics = Topics.ORDER_PLACED)
    // [METHOD] [PARAMETER] record: the raw message. The value is the JSON TEXT.
    public void onOrderPlaced(ConsumerRecord<String, String> record){
        // [LOCAL VARIABLE] [METHOD CALL] readValue(text, Type.class): JSON → our record.
        //   Broken JSON throws a JacksonException → not retryable → straight to the DLT.
        OrderPlacedEvent event = jsonMapper.readValue(record.value(), OrderPlacedEvent.class);
        // [METHOD CALL] Our own sanity checks.
        validate(event);
        // [LOCAL VARIABLE] Apply it (or detect a duplicate).
        boolean applied = statsService.recordOrder(event);

        if(applied){
            // [METHOD CALL] Evict AFTER the commit, so the next read is guaranteed to see the new numbers.
            cacheEvictor.evictAfterOrder(event);
            log.info("Applied order {} (event {}) from partition {} offset {}",
                    event.orderId(), event.eventId(), record.partition(), record.offset());
        }else{
            log.info("Skipping duplicate event {} for order {} (partition {} offset {})",
                    event.eventId(), event.orderId(), record.partition(), record.offset());
        }
    }
    // [STATIC METHOD] Reject events that parse fine but can't be meaningful.
    private static void validate(OrderPlacedEvent event){
        if (event.eventId() == null || event.orderId() == null || event.occurredAt() == null){
            throw new InvalidEventException("Event is missing eventId, orderId or occurredAt");
        }
        if (event.items() == null || event.items().isEmpty()){
            throw new InvalidEventException("Event " + event.eventId() + " has no items");
        }
        // for-each: every item needs its ids, a price and a positive quantity.
        for (OrderPlacedEvent.Item item : event.items()){
            if(item.productId() == null || item.sellerId() == null || item.unitPrice() == null || item.quantity() == null || item.quantity() <= 0){
                throw new InvalidEventException("Event " + event.eventId() + " has an invalid item");
            }
        }
    }
}
