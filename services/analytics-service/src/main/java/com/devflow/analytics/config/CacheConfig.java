package com.devflow.analytics.config;

import com.devflow.analytics.cache.CacheNames;
import com.devflow.analytics.dto.SellerStatsResponse;
import com.devflow.analytics.dto.TopProducts;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;

@Configuration
@EnableCaching
// [CLASS] "implements CachingConfigurer": we provide the custom error handler below.
public class CacheConfig implements CachingConfigurer {
    // [ANNOTATION] + [METHOD] [BG-STARTUP ③] The CacheManager that @Cacheable will use.
    //   [PARAMETER] connectionFactory: Boot builds it from spring.data.redis.* in application.yaml.
    @Bean
    public RedisCacheManager cacheManager (RedisConnectionFactory connectionFactory){
        // [LOCAL VARIABLE] Defaults for every cache: never cache null, expire after 60 seconds.
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .entryTtl(Duration.ofSeconds(60));
        // [STATIC METHOD CALL] RedisCacheManager.builder(...) → a builder OBJECT (builder pattern).
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaults)
                // [METHOD CALL] Per-cache settings: which TYPE to (de)serialize, and its own TTL.
                //   [CONSTRUCTOR CALL] new JacksonJsonRedisSerializer<>(Type.class): values stored as JSON.
                .withCacheConfiguration(CacheNames.TOP_PRODUCTS, defaults
                // [METHOD CALL] Per-cache settings: which TYPE to (de)serialize, and its own TTL.
                //   [CONSTRUCTOR CALL] new JacksonJsonRedisSerializer<>(Type.class): values stored as JSON.
                        .serializeValuesWith(SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(TopProducts.class)))
                        .entryTtl(Duration.ofSeconds(60)))
                .withCacheConfiguration(CacheNames.SELLER_STATS,defaults
                        .serializeValuesWith(SerializationPair.fromSerializer(
                                new JacksonJsonRedisSerializer<>(SellerStatsResponse.class)))
                        .entryTtl(Duration.ofMinutes(5)))
                .build();
    }

    // [ANNOTATION] @Override: replaces the CachingConfigurer interface's default method.
    @Override
    // [METHOD] [BG-REQUEST ④] What to do when a cache operation fails (e.g. Redis is down).
    public CacheErrorHandler errorHandler() {
        // [CONSTRUCTOR CALL] Log the problem and carry on as if it were a cache MISS.
        return new LoggingCacheErrorHandler();
    }
}
