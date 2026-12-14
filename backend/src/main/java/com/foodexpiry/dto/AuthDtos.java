package com.foodexpiry.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 100, message = "must be at least 8 characters") String password,
            @Pattern(regexp = "^$|^[+0-9 ()\\-.]{7,20}$", message = "must be a phone number, e.g. +91 98765 43210")
            String phone) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record AuthResponse(String token, UserDtos.UserResponse user) {}

    /** The ID token ("credential") the Google button gives the browser. */
    public record GoogleLoginRequest(@NotBlank String credential) {}

    /** Public settings the login page needs. googleClientId is null when Google sign-in is off. */
    public record AuthConfig(String appName, String googleClientId) {}
}
