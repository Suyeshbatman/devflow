package com.devflow.analytics;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

// [CLASS] The security rules of the stats API.
class AnalyticsApiIntegrationTest extends AnalyticsIntegrationTestBase {

    @Test
        // [METHOD] No token → 401 [BG-REQUEST ①]
    void sellerStatsRequireAToken() {
        assertThat(mvc.get().uri("/api/analytics/sellers/me").exchange())
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
        // [METHOD] A VIEWER can't see the platform-wide rankings → 403.
    void viewerCannotSeeTopProducts() {
        String token = tokens.forUser(UUID.randomUUID(), "VIEWER");
        assertThat(mvc.get().uri("/api/analytics/products/top")
                .header("Authorization", "Bearer " + token).exchange())
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
        // [METHOD] An ADMIN can → 200 with a JSON array.
    void adminCanSeeTopProducts() {
        String token = tokens.forUser(UUID.randomUUID(), "ADMIN");
        var result = mvc.get().uri("/api/analytics/products/top?limit=3")
                .header("Authorization", "Bearer " + token).exchange();
        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$").asArray().isNotNull();
    }
}
