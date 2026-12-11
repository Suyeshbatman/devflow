package com.devflow.ai.ratelimit;

import com.devflow.ai.TestContainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.testcontainers.utility.TestcontainersConfiguration;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

// [ANNOTATION]s The SAME annotations as AiIntegrationTestBase → the same cached context.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
// [CLASS]
class AiRateLimiterIntegrationTest {

    @Autowired
    private AiRateLimiter limiter;

    @Test
    void allowsTheLimitThenRefuses() {
        String user = UUID.randomUUID().toString();

        for (int i = 1; i <= 20; i++) {
            assertThat(limiter.tryAcquire(user).allowed()).as("request %d", i).isTrue();
        }
        RateLimitDecision over = limiter.tryAcquire(user);

        assertThat(over.allowed()).isFalse();
        assertThat(over.remaining()).isZero();
        assertThat(over.secondsUntilReset()).isBetween(1L, 3600L);
    }
}
