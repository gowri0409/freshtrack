package com.foodexpiry.controller;

import com.foodexpiry.dto.UserDtos.*;
import com.foodexpiry.security.AppUserDetails;
import com.foodexpiry.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/me")
@Tag(name = "Profile & alert settings")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal AppUserDetails user) {
        return userService.getProfile(user.getId());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AppUserDetails user,
                               @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user.getId(), request);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Permanently delete my account, food items, categories and alert history")
    public void deleteAccount(@AuthenticationPrincipal AppUserDetails user) {
        userService.deleteAccount(user.getId());
    }

    @PutMapping
    public UserResponse update(@AuthenticationPrincipal AppUserDetails user,
                               @Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(user.getId(), request);
    }
}
