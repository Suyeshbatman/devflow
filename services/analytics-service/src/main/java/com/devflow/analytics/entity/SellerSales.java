package com.devflow.analytics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "seller_sales")
public class SellerSales {
    @Id
    @Column(name = "seller_id")
    private UUID sellerId;

    @Column(name = "units_sold", nullable = false)
    private long unitsSold;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal revenue;

    @Column(name = "order_count", nullable = false)
    private long orderCount;

    @Column(name = "last_sold_at", nullable = false)
    private Instant lastSoldAt;

    // [CONSTRUCTOR]
    protected SellerSales() {
    }

    //---------Getters------------


    public UUID getSellerId() {
        return sellerId;
    }

    public long getUnitsSold() {
        return unitsSold;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public Instant getLastSoldAt() {
        return lastSoldAt;
    }

    public long getOrderCount() {
        return orderCount;
    }
}
