package com.foodexpiry.dto;

import com.foodexpiry.entity.Disposition;
import com.foodexpiry.entity.ExpiryStatus;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;

public final class FoodDtos {
    private FoodDtos() {}

    public record FoodItemRequest(
            @NotBlank @Size(max = 120) String name,
            Long categoryId,
            @Positive Double quantity,
            @Size(max = 20) String unit,
            @PastOrPresent LocalDate purchaseDate,
            @NotNull LocalDate expiryDate,
            @Size(max = 500) String notes) {}

    public record FoodItemResponse(
            Long id,
            String name,
            Long categoryId,
            String categoryName,
            double quantity,
            String unit,
            LocalDate purchaseDate,
            LocalDate expiryDate,
            String notes,
            Disposition disposition,
            LocalDate dispositionDate,
            ExpiryStatus status,
            long daysRemaining,
            Instant createdAt) {}
}
