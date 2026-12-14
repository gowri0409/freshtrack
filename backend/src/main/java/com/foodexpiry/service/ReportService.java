package com.foodexpiry.service;

import com.foodexpiry.dto.FoodDtos.FoodItemResponse;
import com.foodexpiry.dto.ReportDtos.*;
import com.foodexpiry.entity.Disposition;
import com.foodexpiry.entity.ExpiryStatus;
import com.foodexpiry.entity.FoodItem;
import com.foodexpiry.repository.FoodItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class ReportService {

    private final FoodItemRepository foodItemRepository;
    private final FoodItemService foodItemService;
    private final UserService userService;
    private final ExpiryService expiryService;

    public ReportService(FoodItemRepository foodItemRepository, FoodItemService foodItemService,
                         UserService userService, ExpiryService expiryService) {
        this.foodItemRepository = foodItemRepository;
        this.foodItemService = foodItemService;
        this.userService = userService;
        this.expiryService = expiryService;
    }

    @Transactional(readOnly = true)
    public ReportResponse report(Long userId, int months) {
        int threshold = userService.getUser(userId).getExpiryThresholdDays();
        LocalDate today = expiryService.today();
        List<FoodItem> all = foodItemRepository.findAllByUser(userId);
        List<FoodItemResponse> active = all.stream()
                .filter(f -> f.getDisposition() == Disposition.ACTIVE)
                .map(f -> foodItemService.toResponse(f, threshold)).toList();

        return new ReportResponse(
                stats(all, active),
                categoryDistribution(active),
                wastageTrend(all, today, months),
                active.stream().filter(r -> r.status() == ExpiryStatus.EXPIRED)
                        .sorted(Comparator.comparing(FoodItemResponse::expiryDate)).toList());
    }

    private InventoryStats stats(List<FoodItem> all, List<FoodItemResponse> active) {
        long consumed = all.stream().filter(f -> f.getDisposition() == Disposition.CONSUMED).count();
        long wasted = all.stream().filter(f -> f.getDisposition() == Disposition.WASTED).count();
        long expiredActive = active.stream().filter(r -> r.status() == ExpiryStatus.EXPIRED).count();
        Double wasteRate = consumed + wasted == 0 ? null
                : Math.round(1000.0 * wasted / (consumed + wasted)) / 10.0;
        return new InventoryStats(all.size(), active.size(), consumed, wasted, expiredActive, wasteRate);
    }

    private List<CategoryCount> categoryDistribution(List<FoodItemResponse> active) {
        Map<String, long[]> byCategory = new TreeMap<>();
        for (FoodItemResponse r : active) {
            String key = r.categoryName() != null ? r.categoryName() : "Uncategorized";
            long[] c = byCategory.computeIfAbsent(key, k -> new long[3]);
            c[r.status().ordinal()]++;
        }
        return byCategory.entrySet().stream()
                .map(e -> {
                    long[] c = e.getValue();
                    return new CategoryCount(e.getKey(), c[0], c[1], c[2], c[0] + c[1] + c[2]);
                })
                .sorted(Comparator.comparingLong(CategoryCount::total).reversed())
                .toList();
    }

    private List<MonthlyTrend> wastageTrend(List<FoodItem> all, LocalDate today, int months) {
        YearMonth current = YearMonth.from(today);
        List<MonthlyTrend> trend = new ArrayList<>();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth month = current.minusMonths(i);
            long consumed = 0, wasted = 0, expired = 0;
            for (FoodItem f : all) {
                if (f.getDispositionDate() != null && YearMonth.from(f.getDispositionDate()).equals(month)) {
                    if (f.getDisposition() == Disposition.CONSUMED) consumed++;
                    if (f.getDisposition() == Disposition.WASTED) wasted++;
                }
                boolean expiredBeforeUse = f.getExpiryDate().isBefore(today)
                        && YearMonth.from(f.getExpiryDate()).equals(month)
                        && (f.getDisposition() != Disposition.CONSUMED
                            || f.getDispositionDate().isAfter(f.getExpiryDate()));
                if (expiredBeforeUse) expired++;
            }
            trend.add(new MonthlyTrend(month.toString(), consumed, wasted, expired));
        }
        return trend;
    }
}
