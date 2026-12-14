package com.foodexpiry.dto;

import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record DashboardSummary(
            long totalItems,
            long freshCount,
            long expiringSoonCount,
            long expiredCount,
            long categoryCount,
            int expiryThresholdDays,
            List<FoodDtos.FoodItemResponse> expiringSoon,
            List<FoodDtos.FoodItemResponse> recentlyExpired) {}
}
