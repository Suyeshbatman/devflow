package com.devflow.analytics.dto;

import com.devflow.analytics.entity.ProductSales;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// [RECORD] One product's stats in API responses.
public record ProductStatsResponse(UUID productId, String productName, UUID sellerId,
                                   long unitsSold, BigDecimal revenue, long orderCount, Instant lastSoldAt
) {
    // [STATIC METHOD] entity → DTO
    public static ProductStatsResponse from(ProductSales s) {
        return new ProductStatsResponse(s.getProductId(), s.getProductName(), s.getSellerId(),
                s.getUnitsSold(), s.getRevenue(), s.getOrderCount(), s.getLastSoldAt());
    }
}
