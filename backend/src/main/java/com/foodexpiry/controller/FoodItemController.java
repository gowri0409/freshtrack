package com.foodexpiry.controller;

import com.foodexpiry.dto.FoodDtos.*;
import com.foodexpiry.entity.Disposition;
import com.foodexpiry.entity.ExpiryStatus;
import com.foodexpiry.exception.BadRequestException;
import com.foodexpiry.security.AppUserDetails;
import com.foodexpiry.service.FoodItemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/foods")
@Tag(name = "Food inventory")
public class FoodItemController {

    private final FoodItemService foodItemService;

    public FoodItemController(FoodItemService foodItemService) {
        this.foodItemService = foodItemService;
    }

    @GetMapping
    @Operation(summary = "List food items, sorted by expiry date")
    public List<FoodItemResponse> list(
            @AuthenticationPrincipal AppUserDetails user,
            @Parameter(description = "ACTIVE (default), CONSUMED, WASTED or ALL")
            @RequestParam(defaultValue = "ACTIVE") String disposition,
            @RequestParam(required = false) ExpiryStatus status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false, name = "q") String query) {
        Disposition d;
        try {
            d = "ALL".equalsIgnoreCase(disposition) ? null : Disposition.valueOf(disposition.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("disposition must be ACTIVE, CONSUMED, WASTED or ALL");
        }
        return foodItemService.list(user.getId(), d, status, categoryId, query);
    }

    @GetMapping("/{id}")
    public FoodItemResponse get(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        return foodItemService.get(user.getId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FoodItemResponse create(@AuthenticationPrincipal AppUserDetails user,
                                   @Valid @RequestBody FoodItemRequest request) {
        return foodItemService.create(user.getId(), request);
    }

    @PutMapping("/{id}")
    public FoodItemResponse update(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id,
                                   @Valid @RequestBody FoodItemRequest request) {
        return foodItemService.update(user.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        foodItemService.delete(user.getId(), id);
    }

    @PatchMapping("/{id}/consume")
    @Operation(summary = "Mark an item as eaten / used up")
    public FoodItemResponse consume(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        return foodItemService.setDisposition(user.getId(), id, Disposition.CONSUMED);
    }

    @PatchMapping("/{id}/waste")
    @Operation(summary = "Mark an item as thrown away")
    public FoodItemResponse waste(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        return foodItemService.setDisposition(user.getId(), id, Disposition.WASTED);
    }

    @PatchMapping("/{id}/restore")
    @Operation(summary = "Put a consumed or wasted item back in the inventory")
    public FoodItemResponse restore(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id) {
        return foodItemService.setDisposition(user.getId(), id, Disposition.ACTIVE);
    }
}
