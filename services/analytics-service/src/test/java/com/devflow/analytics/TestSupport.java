package com.devflow.analytics;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

// [CLASS] Small static helpers shared by the tests.
final class TestSupport {

    // [CONSTRUCTOR]
    private TestSupport() {
    }

    // [INTERFACE] A FUNCTIONAL INTERFACE (exactly one abstract method), so a LAMBDA can be passed for it.
    //   Like Runnable, but allowed to throw checked exceptions.
    @FunctionalInterface
    interface Check {
        void run() throws Exception;
    }

    // [STATIC METHOD] Retry the check until it passes, or fail with the LAST AssertionError after the timeout.
    static void eventually(Duration timeout, Check check) throws Exception {
        // [LOCAL VARIABLE] The time to give up.
        long deadline = System.nanoTime() + timeout.toNanos();
        while (true) {
            try {
                check.run();          // [METHOD CALL] Runs the lambda's assertions.
                return;               // They passed, so we're done.
            } catch (AssertionError notYet) {
                if (System.nanoTime() > deadline) {
                    throw notYet;     // Out of time: report the real assertion failure.
                }
                Thread.sleep(200);    // [STATIC METHOD CALL] Wait a little, then try again.
            }
        }
    }

    // [STATIC METHOD] An OrderPlaced event as RAW JSON, exactly as the marketplace sends it
    //   (including buyerId and totalAmount, which analytics ignores: the tolerant reader).
    static String orderPlacedJson(UUID eventId, UUID orderId, UUID productId, UUID sellerId,
                                  String productName, BigDecimal unitPrice, int quantity) {
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(quantity));
        return """
                {"eventId":"%s","occurredAt":"2026-12-09T18:00:00Z","orderId":"%s",
                 "buyerId":"%s","totalAmount":%s,
                 "items":[{"productId":"%s","productName":"%s","sellerId":"%s","unitPrice":%s,"quantity":%d}]}
                """.formatted(eventId, orderId, UUID.randomUUID(), total,
                productId, productName, sellerId, unitPrice, quantity);
    }
}