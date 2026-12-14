package com.foodexpiry.service;

import com.foodexpiry.dto.CategoryDtos.CategoryRequest;
import com.foodexpiry.dto.CategoryDtos.CategoryResponse;
import com.foodexpiry.entity.Category;
import com.foodexpiry.entity.Disposition;
import com.foodexpiry.entity.FoodItem;
import com.foodexpiry.exception.ConflictException;
import com.foodexpiry.exception.ResourceNotFoundException;
import com.foodexpiry.repository.CategoryRepository;
import com.foodexpiry.repository.FoodItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final FoodItemRepository foodItemRepository;
    private final UserService userService;

    public CategoryService(CategoryRepository categoryRepository, FoodItemRepository foodItemRepository,
                           UserService userService) {
        this.categoryRepository = categoryRepository;
        this.foodItemRepository = foodItemRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Long userId) {
        Map<Long, Long> counts = foodItemRepository.findByUserAndDisposition(userId, Disposition.ACTIVE).stream()
                .filter(f -> f.getCategory() != null)
                .collect(Collectors.groupingBy(f -> f.getCategory().getId(), Collectors.counting()));
        return categoryRepository.findByUserIdOrderByNameAsc(userId).stream()
                .map(c -> CategoryResponse.from(c, counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public Category getOwned(Long userId, Long categoryId) {
        return categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest req) {
        String name = req.name().trim();
        if (categoryRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw new ConflictException("Category '" + name + "' already exists");
        }
        Category saved = categoryRepository.save(new Category(name, userService.getUser(userId)));
        return CategoryResponse.from(saved, 0);
    }

    @Transactional
    public CategoryResponse rename(Long userId, Long categoryId, CategoryRequest req) {
        Category category = getOwned(userId, categoryId);
        String name = req.name().trim();
        if (!category.getName().equalsIgnoreCase(name)
                && categoryRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw new ConflictException("Category '" + name + "' already exists");
        }
        category.setName(name);
        long count = foodItemRepository.findByUserAndDisposition(userId, Disposition.ACTIVE).stream()
                .map(FoodItem::getCategory)
                .filter(c -> c != null && c.getId().equals(categoryId)).count();
        return CategoryResponse.from(category, count);
    }

    /** Deleting a category keeps its food items; they become uncategorized. */
    @Transactional
    public void delete(Long userId, Long categoryId) {
        Category category = getOwned(userId, categoryId);
        foodItemRepository.clearCategory(category.getId());
        categoryRepository.delete(category);
    }
}
