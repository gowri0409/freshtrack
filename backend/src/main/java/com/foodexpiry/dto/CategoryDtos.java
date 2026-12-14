package com.foodexpiry.dto;

import com.foodexpiry.entity.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CategoryDtos {
    private CategoryDtos() {}

    public record CategoryRequest(@NotBlank @Size(max = 60) String name) {}

    public record CategoryResponse(Long id, String name, long itemCount) {
        public static CategoryResponse from(Category c, long itemCount) {
            return new CategoryResponse(c.getId(), c.getName(), itemCount);
        }
    }
}
