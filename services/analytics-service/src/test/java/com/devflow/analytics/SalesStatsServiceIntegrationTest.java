package com.devflow.analytics;

import com.devflow.analytics.event.OrderPlacedEvent;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class SalesStatsServiceIntegrationTest extends AnalyticsIntegrationTestBase {

    // [STATIC METHOD] Helper: an event with ONE line.
    private static OrderPlacedEvent event(UUID eventId, UUID productId, UUID sellerId, String price, int qty) {
        return new OrderPlacedEvent(eventId, Instant.now(), UUID.randomUUID(),
                List.of(new OrderPlacedEvent.Item(productId, "Test Tool", sellerId, new BigDecimal(price), qty)));
    }

    @Test
        // [METHOD] A new event is applied: product totals are created.
    void newEventIsApplied() {
        UUID productId = UUID.randomUUID();

        // [METHOD CALL] [BG-REQUEST ①]
        boolean applied = statsService.recordOrder(event(UUID.randomUUID(), productId, UUID.randomUUID(), "19.99", 2));

        assertThat(applied).isTrue();
        // [METHOD CALL] .orElseThrow(): fails the test if the row doesn't exist.
        var stats = productSales.findById(productId).orElseThrow();
        assertThat(stats.getUnitsSold()).isEqualTo(2);
        assertThat(stats.getRevenue()).isEqualByComparingTo("39.98");
        assertThat(stats.getOrderCount()).isEqualTo(1);
    }

    @Test
        // [METHOD] The SAME eventId twice → applied once, counted once (idempotency).
    void duplicateEventIsIgnored() {
        UUID eventId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        OrderPlacedEvent e = event(eventId, productId, UUID.randomUUID(), "10.00", 1);

        assertThat(statsService.recordOrder(e)).isTrue();
        assertThat(statsService.recordOrder(e)).isFalse();     // the second time it's skipped

        assertThat(productSales.findById(productId).orElseThrow().getUnitsSold()).isEqualTo(1);
    }

    @Test
        // [METHOD] Two DIFFERENT events for the same product and seller → the totals add up (the upsert).
    void separateEventsAccumulate() {
        UUID productId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();

        statsService.recordOrder(event(UUID.randomUUID(), productId, sellerId, "5.00", 1));
        statsService.recordOrder(event(UUID.randomUUID(), productId, sellerId, "5.00", 3));

        var seller = sellerSales.findById(sellerId).orElseThrow();
        assertThat(seller.getUnitsSold()).isEqualTo(4);
        assertThat(seller.getRevenue()).isEqualByComparingTo("20.00");
        assertThat(seller.getOrderCount()).isEqualTo(2);
    }
}