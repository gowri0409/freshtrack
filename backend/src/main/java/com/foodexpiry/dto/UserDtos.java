package com.foodexpiry.dto;

import com.foodexpiry.entity.User;
import jakarta.validation.constraints.*;

public final class UserDtos {
    private UserDtos() {}

    public record UserResponse(Long id, String name, String email, String phone,
                               boolean emailNotifications,
                               int expiryThresholdDays, int reminderIntervalHours, boolean hasPassword) {
        public static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                    u.isEmailNotifications(), u.getExpiryThresholdDays(),
                    u.getReminderIntervalHours(), u.hasLocalPassword());
        }
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String name,
            @Pattern(regexp = "^$|^[+0-9 ()\\-.]{7,20}$", message = "must be a phone number, e.g. +91 98765 43210")
            String phone,
            boolean emailNotifications,
            @Min(1) @Max(30) int expiryThresholdDays,
            /** 0 = once only; otherwise repeat every N hours (max one week). */
            @Min(0) @Max(168) int reminderIntervalHours) {}

    /** currentPassword is required unless the account has no password yet (Google sign-up). */
    public record ChangePasswordRequest(
            String currentPassword,
            @NotBlank @Size(min = 8, max = 100, message = "must be at least 8 characters") String newPassword) {}
}
