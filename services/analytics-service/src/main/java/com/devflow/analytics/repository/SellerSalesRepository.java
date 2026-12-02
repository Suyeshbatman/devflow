package com.devflow.analytics.repository;

import com.devflow.analytics.entity.SellerSales;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// [INTERFACE]
public interface SellerSalesRepository extends JpaRepository<SellerSales, UUID> {

    // [METHOD] (declared) The same atomic upsert pattern, per seller.
    @Modifying
    @Query(value = """
            INSERT INTO seller_sales (seller_id, units_sold, revenue, order_count, last_sold_at)
            VALUES (:sellerId, :units, :revenue, 1, :soldAt)
            ON CONFLICT (seller_id) DO UPDATE SET
                units_sold   = seller_sales.units_sold + EXCLUDED.units_sold,
                revenue      = seller_sales.revenue + EXCLUDED.revenue,
                order_count  = seller_sales.order_count + 1,
                last_sold_at = GREATEST(seller_sales.last_sold_at, EXCLUDED.last_sold_at)
            """, nativeQuery = true)
    void recordSale(@Param("sellerId") UUID sellerId,
                    @Param("units") long units,
                    @Param("revenue") BigDecimal revenue,
                    @Param("soldAt") Instant soldAt);
}