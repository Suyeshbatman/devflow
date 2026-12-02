package com.devflow.analytics.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// [RECORD] OUR view of the marketplace's event: only the fields analytics needs (the TOLERANT READER).
//   The JSON also contains buyerId and totalAmount; they're ignored. Names must match the JSON keys EXACTLY.
public record OrderPlacedEvent (
        UUID eventId,
        Instant occurredAt,
        UUID orderId,
        List<Item> items
) {
    // [RECORD] One line of the order.
    public record Item(
            UUID productId,
            String productName,
            UUID sellerId,
            BigDecimal unitPrice,
            Integer quantity // a WRAPPER type, so a missing value is null (detectable), not 0
    ){
        // [METHOD] unitPrice × quantity
        public BigDecimal lineTotal(){
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
    }
}
