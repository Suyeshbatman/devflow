package com.devflow.notification.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// [RECORD] What the browser receives, as JSON. "type" lets a frontend handle different kinds of alert.
public record SaleNotification(
        String type,          // [RECORD COMPONENT] always "SALE" for now
        UUID orderId,         // [RECORD COMPONENT]
        String message,       // [RECORD COMPONENT] ready to display, e.g. "You sold 2 × Git Hooks Pro 2"
        int unitsSold,        // [RECORD COMPONENT] this seller's units in this order
        BigDecimal amount,    // [RECORD COMPONENT] this seller's revenue from this order
        Instant occurredAt    // [RECORD COMPONENT]
) {
}
