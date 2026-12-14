package com.foodexpiry.service;

import com.foodexpiry.dto.DashboardDtos.DashboardSummary;
import com.foodexpiry.dto.FoodDtos.FoodItemResponse;
import com.foodexpiry.entity.Disposition;
import com.foodexpiry.entity.ExpiryStatus;
import com.foodexpiry.entity.User;
import com.foodexpiry.repository.CategoryRepository;
import com.foodexpiry.repository.FoodItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private static final int LIST_LIMIT = 5;

    private final FoodItemRepository foodItemRepository;
    private final CategoryRepository categoryRepository;
    private final FoodItemService foodItemService;
    private final UserService userService;

    public DashboardService(FoodItemRepository foodItemRepository, CategoryRepository categoryRepository,
                            FoodItemService foodItemService, UserService userService) {
        this.foodItemRepository = foodItemRepository;
        this.categoryRepository = categoryRepository;
        this.foodItemService = foodItemService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary(Long userId) {
        User user = userService.getUser(userId);
        int threshold = user.getExpiryThresholdDays();
        List<FoodItemResponse> active = foodItemRepository.findByUserAndDisposition(userId, Disposition.ACTIVE)
                .stream().map(f -> foodItemService.toResponse(f, threshold)).toList();

        long fresh = count(active, ExpiryStatus.FRESH);
        long soon = count(active, ExpiryStatus.EXPIRING_SOON);
        long expired = count(active, ExpiryStatus.EXPIRED);

        List<FoodItemResponse> expiringSoon = active.stream()
                .filter(r -> r.status() == ExpiryStatus.EXPIRING_SOON)
                .sorted(Comparator.comparing(FoodItemResponse::expiryDate))
                .limit(LIST_LIMIT).toList();
        List<FoodItemResponse> recentlyExpired = active.stream()
                .filter(r -> r.status() == ExpiryStatus.EXPIRED)
                .sorted(Comparator.comparing(FoodItemResponse::expiryDate).reversed())
                .limit(LIST_LIMIT).toList();

        return new DashboardSummary(active.size(), fresh, soon, expired,
                categoryRepository.findByUserIdOrderByNameAsc(userId).size(),
                threshold, expiringSoon, recentlyExpired);
    }

    private static long count(List<FoodItemResponse> items, ExpiryStatus status) {
        return items.stream().filter(r -> r.status() == status).count();
    }
}
