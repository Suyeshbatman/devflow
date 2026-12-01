package com.devflow.marketplace;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MarketplaceServiceApplicationTests {

	// [ANNOTATION] + [METHOD] Passes if every bean starts: migrations match the entities, the GraphQL
	//   schema loads, the security config is valid, and so on.
	@Test
	void contextLoads() {
	}

}
