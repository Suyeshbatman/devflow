package com.devflow.marketplace.entity;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// [CLASS] Order and Product are plain Java objects, so they can be tested with nothing else running.
//   These are the fastest tests you can have.
class OrderTest {
    // [STATIC METHOD] Helper: an in-memory product with this price.
    private static Product product(String price) {
        return new Product(UUID.randomUUID(), "Tool", "Description",
                ProductCategory.LIBRARY, new BigDecimal(price));
    }

    @Test
        // [METHOD] The total = the sum of line totals: 2 × 19.99 + 1 × 5.00 = 44.98
    void totalIsSumOfLineTotals() {
        Order order = new Order(UUID.randomUUID());

        order.addItem(product("19.99"), 2);
        order.addItem(product("5.00"), 1);

        // [METHOD CALL] isEqualByComparingTo: compares the NUMERIC value (compareTo), ignoring scale.
        assertThat(order.getTotalAmount()).isEqualByComparingTo("44.98");
        assertThat(order.getItems()).hasSize(2);
    }

    @Test
        // [METHOD] The item copied the price at purchase time; later product changes don't affect it.
    void itemKeepsPriceSnapshotWhenProductChanges() {
        Product product = product("19.99");
        Order order = new Order(UUID.randomUUID());
        order.addItem(product, 1);

        // [METHOD CALL] The seller changes the product afterwards.
        product.update("Renamed", "New description", ProductCategory.LIBRARY, new BigDecimal("99.00"));

        // [METHOD CALL] .getFirst(): the first element of a List (added in Java 21).
        assertThat(order.getItems().getFirst().getUnitPrice()).isEqualByComparingTo("19.99");
        assertThat(order.getItems().getFirst().getProductName()).isEqualTo("Tool");
    }

    @Test
        // [METHOD] getItems() is read-only, so nobody can bypass addItem() and break the total.
    void itemsListIsReadOnly() {
        Order order = new Order(UUID.randomUUID());

        // UnsupportedOperationException: a Java standard library CLASS, thrown by unmodifiable lists.
        assertThatThrownBy(() -> order.getItems().add(null))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
        // [METHOD] A "learning test": it documents WHY we use isEqualByComparingTo for money.
    void bigDecimalEqualsComparesScaleButCompareToDoesNot() {
        BigDecimal a = new BigDecimal("19.9");    // scale 1
        BigDecimal b = new BigDecimal("19.90");   // scale 2

        assertThat(a.equals(b)).isFalse();        // equals: same value AND same scale
        assertThat(a.compareTo(b)).isZero();      // compareTo: same numeric value
    }
}
