package com.devflow.analytics.repository;

import com.devflow.analytics.entity.ProcessedEvent;
import com.devflow.analytics.entity.ProductSales;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

// [INTERFACE] Inherited findAll(Pageable) gives us "top N by revenue".
public interface ProductSalesRepository extends JpaRepository<ProductSales, UUID> {

    List<ProductSales> findTop50BySellerIdOrderByRevenueDesc(UUID sellerId);
    // [METHOD] (declared) An ATOMIC UPSERT: insert the first sale, or add to the existing totals.
    //   EXCLUDED = the row we TRIED to insert (the new values); product_sales.x = the EXISTING row's value.
    //   GREATEST(a, b) keeps the later timestamp, even if events arrive out of order.
    //   It's all one statement, so concurrent consumers can never lose an update.
    @Modifying
    @Query(value = """
            INSERT INTO product_sales
                (product_id, product_name, seller_id, units_sold, revenue, order_count, last_sold_at)
            VALUES
                (:productId, :productName, :sellerId, :units, :revenue, 1, :soldAt)
            ON CONFLICT (product_id) DO UPDATE SET
                product_name = EXCLUDED.product_name,
                units_sold   = product_sales.units_sold + EXCLUDED.units_sold,
                revenue      = product_sales.revenue + EXCLUDED.revenue,
                order_count  = product_sales.order_count + 1,
                last_sold_at = GREATEST(product_sales.last_sold_at, EXCLUDED.last_sold_at)
            """, nativeQuery = true)

    void recordSale(@Param("productId") UUID productId,
                     @Param("productName") String productName,
                     @Param("sellerId") UUID sellerId,
                     @Param("units") long units,
                     @Param("revenue") BigDecimal revenue,
                     @Param("soldAt") Instant soldAt);

}
