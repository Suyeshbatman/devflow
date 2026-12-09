package com.devflow.notification.messaging;

import com.devflow.notification.dto.SaleNotification;
import com.devflow.notification.event.OrderPlacedEvent;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
// [CLASS] Bridges Kafka to WebSockets: one OrderPlaced event → one live alert per seller in the order.
public class SaleNotificationListener {

    // [CONSTANT]
    private static final Logger log = LoggerFactory.getLogger(SaleNotificationListener.class);

    // [FIELD]s [BG-STARTUP ①]
    private final JsonMapper jsonMapper;
    private final SimpMessagingTemplate messagingTemplate;

    // [CONSTRUCTOR]
    public SaleNotificationListener(JsonMapper jsonMapper, SimpMessagingTemplate messagingTemplate) {
        this.jsonMapper = jsonMapper;
        this.messagingTemplate = messagingTemplate;
    }

    // [ANNOTATION] [BG-STARTUP ② / BG-THREAD ③]
    @KafkaListener(topics = Topics.ORDER_PLACED)
    // [METHOD]
    public void onOrderPlaced(ConsumerRecord<String, String> record) {
        // [LOCAL VARIABLE] Parse the JSON. Notifications are best-effort: a broken message is logged and
        //   SKIPPED (no retries, no DLT). A missed alert is not worth blocking the partition for.
        OrderPlacedEvent event;
        try {
            event = jsonMapper.readValue(record.value(), OrderPlacedEvent.class);
        } catch (JacksonException ex) {
            log.warn("Skipping unreadable message at partition {} offset {}", record.partition(), record.offset());
            return;
        }
        if (event.items() == null || event.items().isEmpty()) {
            return;
        }

        // [LOCAL VARIABLE] One order can contain products from several sellers → group the items by seller.
        Map<UUID, List<OrderPlacedEvent.Item>> itemsBySeller = event.items().stream()
                .collect(Collectors.groupingBy(OrderPlacedEvent.Item::sellerId));

        // [METHOD CALL] One alert per seller, with only THEIR items.
        itemsBySeller.forEach((sellerId, items) -> {
            int units = items.stream().mapToInt(OrderPlacedEvent.Item::quantity).sum();
            BigDecimal amount = items.stream()
                    .map(OrderPlacedEvent.Item::lineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            // [LOCAL VARIABLE] A readable summary, e.g. "You sold 2 × Git Hooks Pro 2, 1 × Lint Pack"
            String summary = items.stream()
                    .map(i -> i.quantity() + " × " + i.productName())
                    .collect(Collectors.joining(", "));

            // [LOCAL VARIABLE] + [CONSTRUCTOR CALL]
            SaleNotification notification = new SaleNotification(
                    "SALE", event.orderId(), "You sold " + summary, units, amount, event.occurredAt());

            // [METHOD CALL] [BG-REQUEST ④] Push to every open WebSocket session of THIS seller.
            messagingTemplate.convertAndSendToUser(sellerId.toString(), "/queue/notifications", notification);
            log.info("Pushed sale notification for order {} to seller {}", event.orderId(), sellerId);
        });
    }
}
