package com.foodexpiry.dto;

import java.util.List;

public final class ReportDtos {
    private ReportDtos() {}

    public record InventoryStats(
            long totalTracked,
            long active,
            long consumed,
            long wasted,
            long expiredActive,
            /** wasted / (consumed + wasted), 0..100; null when nothing has been used up yet. */
            Double wasteRatePercent) {}

    public record CategoryCount(String category, long fresh, long expiringSoon, long expired, long total) {}

    /** One month in the wastage trend. {@code expired} = items that expired that month and were never consumed. */
    public record MonthlyTrend(String month, long consumed, long wasted, long expired) {}

    public record ReportResponse(
            InventoryStats stats,
            List<CategoryCount> categoryDistribution,
            List<MonthlyTrend> wastageTrend,
            List<FoodDtos.FoodItemResponse> expiredItems) {}
}
