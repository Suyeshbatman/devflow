package com.devflow.analytics.controller;

import com.devflow.analytics.dto.ProductStatsResponse;
import com.devflow.analytics.dto.SellerStatsResponse;
import com.devflow.analytics.security.CurrentUser;
import com.devflow.analytics.service.SalesStatsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
// [CLASS] A read-only stats API.
public class AnalyticsController {
    private final SalesStatsService statsService;

    public AnalyticsController(SalesStatsService statsService) {
        this.statsService = statsService;
    }
    // [ANNOTATION] GET /api/analytics/sellers/me → the CALLER's own seller stats.
    @GetMapping("/sellers/me")
    public SellerStatsResponse mySellerStats(@AuthenticationPrincipal Jwt jwt){
        return statsService.sellerStats(CurrentUser.from(jwt).id());
    }
    // [ANNOTATION] GET /api/analytics/products/top?limit=5 → ADMIN only (SecurityConfig).
    @GetMapping("/products/top")
    // [METHOD] [PARAMETER] limit: optional, defaulting to 5.
    public List<ProductStatsResponse> topProducts(@RequestParam(defaultValue = "5") int limit){
        return statsService.topProducts(limit).products();
    }

    // [ANNOTATION] GET /api/analytics/sellers/me/products → the CALLER's products, by revenue.
    @GetMapping("/sellers/me/products")
    // [METHOD]
    public List<ProductStatsResponse> myProductStats(@AuthenticationPrincipal Jwt jwt) {
        return statsService.sellerProducts(CurrentUser.from(jwt).id());
    }

}
