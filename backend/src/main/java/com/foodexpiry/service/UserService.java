package com.foodexpiry.service;

import com.foodexpiry.config.AppProperties;
import com.foodexpiry.dto.UserDtos.ChangePasswordRequest;
import com.foodexpiry.dto.UserDtos.UpdateProfileRequest;
import com.foodexpiry.dto.UserDtos.UserResponse;
import com.foodexpiry.entity.User;
import com.foodexpiry.exception.BadRequestException;
import com.foodexpiry.exception.ResourceNotFoundException;
import com.foodexpiry.repository.CategoryRepository;
import com.foodexpiry.repository.FoodItemRepository;
import com.foodexpiry.repository.NotificationLogRepository;
import com.foodexpiry.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AppProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final NotificationLogRepository notificationLogRepository;
    private final FoodItemRepository foodItemRepository;
    private final CategoryRepository categoryRepository;

    public UserService(UserRepository userRepository, AppProperties properties, PasswordEncoder passwordEncoder,
                       NotificationLogRepository notificationLogRepository, FoodItemRepository foodItemRepository,
                       CategoryRepository categoryRepository) {
        this.userRepository = userRepository;
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
        this.notificationLogRepository = notificationLogRepository;
        this.foodItemRepository = foodItemRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public User getUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long id) {
        return UserResponse.from(getUser(id));
    }

    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest req) {
        User user = getUser(id);
        String phone = PhoneNumbers.normalize(req.phone(), properties.phone().defaultCountryCode());
        user.setName(req.name().trim());
        user.setPhone(phone);
        user.setEmailNotifications(req.emailNotifications());
        user.setExpiryThresholdDays(req.expiryThresholdDays());
        user.setReminderIntervalHours(req.reminderIntervalHours());
        return UserResponse.from(user);
    }

    @Transactional
    public void changePassword(Long id, ChangePasswordRequest req) {
        User user = getUser(id);
        if (user.hasLocalPassword()) {
            if (req.currentPassword() == null || !passwordEncoder.matches(req.currentPassword(), user.getPassword())) {
                throw new BadRequestException("Current password is incorrect");
            }
        }
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        user.setLocalPassword(true);
    }

    /** Permanently deletes the account and everything that belongs to it. */
    @Transactional
    public void deleteAccount(Long id) {
        User user = getUser(id);
        notificationLogRepository.deleteAllByUserId(id);
        foodItemRepository.deleteAllByUserId(id);
        categoryRepository.deleteAllByUserId(id);
        userRepository.delete(user);
    }
}
