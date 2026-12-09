package com.devflow.analytics;

import com.devflow.analytics.config.JwtProperties;
import com.devflow.analytics.repository.ProductSalesRepository;
import com.devflow.analytics.repository.SellerSalesRepository;
import com.devflow.analytics.service.SalesStatsService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.utility.TestcontainersConfiguration;

// Identical on every subclass → ONE shared context and ONE set of containers.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestContainersConfiguration.class)
// [CLASS] abstract: shared setup for every analytics integration test.
abstract class AnalyticsIntegrationTestBase {

    // [FIELD]s: the real beans, injected by Spring.
    @Autowired protected SalesStatsService statsService;
    @Autowired protected ProductSalesRepository productSales;
    @Autowired protected SellerSalesRepository sellerSales;
    @Autowired protected CacheManager cacheManager;
    // [BG-STARTUP ②] Boot's producer uses String serializers (from application.yaml), so we send raw JSON text.
    @Autowired protected KafkaTemplate<String, String> kafkaTemplate;
    @Autowired protected ConsumerFactory<String, String> consumerFactory;
    @Autowired protected MockMvcTester mvc;
    @Autowired private JwtProperties jwtProperties;

    // [FIELD]
    protected TestTokens tokens;

    @BeforeEach
    void setUpTokens() {
        tokens = new TestTokens(jwtProperties);
    }
}
