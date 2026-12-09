package com.devflow.analytics.cache;

// [CLASS] Cache names in one place (typos in cache names fail silently, just like topic names).
public final class CacheNames {
    // [CONSTANT] Top products by revenue. Redis keys look like "topProducts::5" (the limit).
    public static final String TOP_PRODUCTS = "topProducts";
    // [CONSTANT] One seller's stats. Keys look like "sellerStats::<sellerId>".
    public static final String SELLER_STATS = "sellerStats";

    private CacheNames(){

    }
}
