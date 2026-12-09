package com.devflow.notification.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// [RECORD] THIS service's view of the event (a tolerant reader): only what notifications need.
public record OrderPlacedEvent(UUID eventId, Instant occurredAt, UUID orderId, List<Item> items) {

    // [RECORD]
    public record Item(UUID productId, String productName, UUID sellerId, BigDecimal unitPrice, Integer quantity) {
        // [METHOD]
        public BigDecimal lineTotal() {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }
}
