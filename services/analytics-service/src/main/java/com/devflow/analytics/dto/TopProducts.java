package com.devflow.analytics.dto;

import java.util.List;

public record TopProducts (
        List<ProductStatsResponse> products
) {
}
