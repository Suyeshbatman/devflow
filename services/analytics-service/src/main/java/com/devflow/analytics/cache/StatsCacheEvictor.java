package com.devflow.analytics.cache;

import com.devflow.analytics.event.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

@Component
// [CLASS] Removes the cached stats that an order just made out of date.
public class StatsCacheEvictor {

    private static final Logger log = LoggerFactory.getLogger(StatsCacheEvictor.class);
    private final CacheManager cacheManager;

    public StatsCacheEvictor(CacheManager cacheManager){
        this.cacheManager = cacheManager;
    }

    public void evictAfterOrder(OrderPlacedEvent event){
        // a cache problem must NEVER fail event processing.
        //   (Code that calls the cache manager directly isn't covered by the error handler in CacheConfig.)
        try {
            // [LOCAL VARIABLE] [METHOD CALL] getCache(name) → a Cache OBJECT (or null if unknown).
            Cache topProducts = cacheManager.getCache(CacheNames.TOP_PRODUCTS);
            if (topProducts != null) {
                // [METHOD CALL] [BG-REQUEST ②] clear(): remove EVERY entry (topProducts::5, ::10, ...).
                //   The ranking may have changed for any limit.
                topProducts.clear();
            }

            Cache sellerStats = cacheManager.getCache(CacheNames.SELLER_STATS);
            if (sellerStats != null) {
                // [METHOD CALL] [BG-REQUEST ③] evict(key): remove ONLY the sellers in this order.
                //   .distinct() = each seller once, even if they sold several items in this order.
                event.items().stream()
                        .map(OrderPlacedEvent.Item::sellerId)
                        .distinct()
                        .forEach(sellerStats::evict);
            }
        } catch (RuntimeException ex) {
            // Stale data will still disappear when its TTL expires (the safety net).
            log.warn("Cache eviction failed for order {}; entries will expire by TTL", event.orderId(), ex);
        }
    }
}
