package com.foodexpiry.controller;

import com.foodexpiry.dto.CategoryDtos.*;
import com.foodexpiry.security.AppUserDetails;
import com.foodexpiry.service.CategoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public List<CategoryResponse> list(@AuthenticationPrincipal AppUserDetails user) {
        return categoryService.list(user.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@AuthenticationPrincipal AppUserDetails user,
                                   @Valid @RequestBody CategoryRequest request) {
        return categoryService.create(user.getId(), request);
    }

    @PutMapping("/{id}")
    public CategoryResponse rename(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id,
                                   @Valid @RequestBody CategoryRequest request) {
        return categoryService.rename(user.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        categoryService.delete(user.getId(), id);
    }
}
