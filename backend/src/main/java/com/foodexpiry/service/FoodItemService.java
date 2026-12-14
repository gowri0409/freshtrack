package com.foodexpiry.service;

import com.foodexpiry.dto.FoodDtos.FoodItemRequest;
import com.foodexpiry.dto.FoodDtos.FoodItemResponse;
import com.foodexpiry.entity.Disposition;
import com.foodexpiry.entity.ExpiryStatus;
import com.foodexpiry.entity.FoodItem;
import com.foodexpiry.entity.User;
import com.foodexpiry.exception.BadRequestException;
import com.foodexpiry.exception.ResourceNotFoundException;
import com.foodexpiry.repository.FoodItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class FoodItemService {

    private final FoodItemRepository foodItemRepository;
    private final CategoryService categoryService;
    private final UserService userService;
    private final ExpiryService expiryService;

    public FoodItemService(FoodItemRepository foodItemRepository, CategoryService categoryService,
                           UserService userService, ExpiryService expiryService) {
        this.foodItemRepository = foodItemRepository;
        this.categoryService = categoryService;
        this.userService = userService;
        this.expiryService = expiryService;
    }

    /**
     * @param disposition ACTIVE by default; null means every item regardless of disposition
     */
    @Transactional(readOnly = true)
    public List<FoodItemResponse> list(Long userId, Disposition disposition, ExpiryStatus status,
                                       Long categoryId, String query) {
        int threshold = userService.getUser(userId).getExpiryThresholdDays();
        List<FoodItem> items = disposition == null
                ? foodItemRepository.findAllByUser(userId)
                : foodItemRepository.findByUserAndDisposition(userId, disposition);
        String q = StringUtils.hasText(query) ? query.trim().toLowerCase(Locale.ROOT) : null;

        return items.stream()
                .filter(f -> categoryId == null
                        || (f.getCategory() != null && f.getCategory().getId().equals(categoryId)))
                .filter(f -> q == null || f.getName().toLowerCase(Locale.ROOT).contains(q))
                .map(f -> toResponse(f, threshold))
                .filter(r -> status == null || r.status() == status)
                .toList();
    }

    @Transactional(readOnly = true)
    public FoodItemResponse get(Long userId, Long id) {
        return toResponse(getOwned(userId, id), userService.getUser(userId).getExpiryThresholdDays());
    }

    @Transactional
    public FoodItemResponse create(Long userId, FoodItemRequest req) {
        User user = userService.getUser(userId);
        FoodItem item = new FoodItem();
        item.setUser(user);
        apply(item, req, userId);
        return toResponse(foodItemRepository.save(item), user.getExpiryThresholdDays());
    }

    @Transactional
    public FoodItemResponse update(Long userId, Long id, FoodItemRequest req) {
        FoodItem item = getOwned(userId, id);
        boolean expiryChanged = !Objects.equals(item.getExpiryDate(), req.expiryDate());
        apply(item, req, userId);
        if (expiryChanged) {
            // New date -> the old alerts no longer apply; allow fresh ones.
            item.getNotifications().clear();
        }
        return toResponse(item, userService.getUser(userId).getExpiryThresholdDays());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        foodItemRepository.delete(getOwned(userId, id));
    }

    /** Mark an item as consumed or wasted (removes it from the live inventory), or back to ACTIVE. */
    @Transactional
    public FoodItemResponse setDisposition(Long userId, Long id, Disposition disposition) {
        FoodItem item = getOwned(userId, id);
        item.setDisposition(disposition);
        item.setDispositionDate(disposition == Disposition.ACTIVE ? null : expiryService.today());
        return toResponse(item, userService.getUser(userId).getExpiryThresholdDays());
    }

    public FoodItemResponse toResponse(FoodItem f, int thresholdDays) {
        var category = f.getCategory();
        return new FoodItemResponse(
                f.getId(), f.getName(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                f.getQuantity(), f.getUnit(), f.getPurchaseDate(), f.getExpiryDate(), f.getNotes(),
                f.getDisposition(), f.getDispositionDate(),
                expiryService.classify(f.getExpiryDate(), thresholdDays),
                expiryService.daysRemaining(f.getExpiryDate()),
                f.getCreatedAt());
    }

    private FoodItem getOwned(Long userId, Long id) {
        return foodItemRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Food item not found"));
    }

    private void apply(FoodItem item, FoodItemRequest req, Long userId) {
        if (req.purchaseDate() != null && req.expiryDate().isBefore(req.purchaseDate())) {
            throw new BadRequestException("Expiry date cannot be before the purchase date");
        }
        item.setName(req.name().trim());
        item.setCategory(req.categoryId() == null ? null : categoryService.getOwned(userId, req.categoryId()));
        item.setQuantity(req.quantity() == null ? 1 : req.quantity());
        item.setUnit(StringUtils.hasText(req.unit()) ? req.unit().trim() : null);
        item.setPurchaseDate(req.purchaseDate());
        item.setExpiryDate(req.expiryDate());
        item.setNotes(StringUtils.hasText(req.notes()) ? req.notes().trim() : null);
    }
}
