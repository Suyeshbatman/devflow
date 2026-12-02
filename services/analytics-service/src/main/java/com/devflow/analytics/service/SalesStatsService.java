package com.devflow.analytics.service;

import com.devflow.analytics.dto.ProductStatsResponse;
import com.devflow.analytics.dto.SellerStatsResponse;
import com.devflow.analytics.event.OrderPlacedEvent;
import com.devflow.analytics.repository.ProcessedEventRepository;
import com.devflow.analytics.repository.ProductSalesRepository;
import com.devflow.analytics.repository.SellerSalesRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SalesStatsService {
    private final ProcessedEventRepository processedEvents;
    private final ProductSalesRepository productSales;
    private final SellerSalesRepository sellerSales;

    public SalesStatsService(ProcessedEventRepository processedEvents, ProductSalesRepository productSales, SellerSalesRepository sellerSales) {
        this.processedEvents = processedEvents;
        this.productSales = productSales;
        this.sellerSales = sellerSales;
    }

    @Transactional
    public boolean recordOrder(OrderPlacedEvent event){
        if (processedEvents.markProcessed(event.eventId()) == 0){
            return false;
        }
        for (OrderPlacedEvent.Item item : event.items()){
            productSales.recordSale(item.productId(), item.productName(), item.sellerId(), item.quantity(), item.lineTotal(), event.occurredAt());
        }

        Map<UUID, List<OrderPlacedEvent.Item>> itemsBySeller = event.items().stream()
                .collect(Collectors.groupingBy(OrderPlacedEvent.Item::sellerId));

        itemsBySeller.forEach((sellerId, items) -> {
            long units = items.stream().mapToLong(OrderPlacedEvent.Item :: quantity).sum();
            BigDecimal revenue = items.stream().map(OrderPlacedEvent.Item::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            sellerSales.recordSale(sellerId, units, revenue, event.occurredAt());
        });
        return true;
    }

    // [ANNOTATION] + [METHOD] The current user's seller stats (all zeros if they've sold nothing).
    @Transactional(readOnly = true)
    public SellerStatsResponse sellerStats(UUID sellerId) {
        return sellerSales.findById(sellerId)
                .map(SellerStatsResponse::from)
                // [METHOD CALL] orElseGet(...) + [LAMBDA]: no row → build the "empty" response instead.
                .orElseGet(() -> SellerStatsResponse.empty(sellerId));
    }

    // [ANNOTATION] + [METHOD] The top N products by revenue.
    @Transactional(readOnly = true)
    public List<ProductStatsResponse> topProducts(int limit) {
        // [LOCAL VARIABLE] Clamp to 1..50.
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        return productSales.findAll(PageRequest.of(0, safeLimit, Sort.by(Sort.Direction.DESC, "revenue")))
                .map(ProductStatsResponse::from)
                // [METHOD CALL] Page.getContent(): just the list of items.
                .getContent();
    }
}
