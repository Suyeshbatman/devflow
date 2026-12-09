package com.devflow.analytics;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.utility.TestcontainersConfiguration;

@SpringBootTest
@Import(TestContainersConfiguration.class)
class AnalyticsServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
