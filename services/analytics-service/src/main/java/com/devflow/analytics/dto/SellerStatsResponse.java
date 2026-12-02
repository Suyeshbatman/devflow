package com.devflow.analytics.dto;

import com.devflow.analytics.entity.SellerSales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// [RECORD] One seller's stats.
public record SellerStatsResponse(UUID sellerId, long unitsSold, BigDecimal revenue,
                                  long orderCount, Instant lastSoldAt) {

    // [STATIC METHOD] entity → DTO
    public static SellerStatsResponse from(SellerSales s) {
        return new SellerStatsResponse(s.getSellerId(), s.getUnitsSold(), s.getRevenue(),
                s.getOrderCount(), s.getLastSoldAt());
    }

    // [STATIC METHOD] "No sales yet": all zeros, instead of a 404.
    //   lastSoldAt is null, because there has never been a sale.
    public static SellerStatsResponse empty(UUID sellerId) {
        return new SellerStatsResponse(sellerId, 0, BigDecimal.ZERO.setScale(2), 0, null);
    }
}
