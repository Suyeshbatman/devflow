package com.devflow.analytics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// [ANNOTATION]s: a READ-ONLY entity. Rows are written ONLY by the atomic upsert SQL in the repository,
//   and Java code just reads them.
@Entity
@Immutable
@Table(name = "product_sales")
public class ProductSales {
    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "product_name", nullable = false, length = 120)
    private String productName;

    @Column(name = "seller_id", nullable = false)
    private UUID sellerId;

    // [FIELD] "long" = a 64-bit whole number, matching BIGINT.
    @Column(name = "units_sold", nullable = false)
    private long unitsSold;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal revenue;

    @Column(name = "order_count", nullable = false)
    private long orderCount;

    @Column(name = "last_sold_at", nullable = false)
    private Instant lastSoldAt;

    // [CONSTRUCTOR] Required by JPA.
    protected ProductSales() {
    }

    //---------Getters--------

    public UUID getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public UUID getSellerId() {
        return sellerId;
    }

    public long getUnitsSold() {
        return unitsSold;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public long getOrderCount() {
        return orderCount;
    }

    public Instant getLastSoldAt() {
        return lastSoldAt;
    }
}
