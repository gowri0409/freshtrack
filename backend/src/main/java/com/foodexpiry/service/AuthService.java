package com.foodexpiry.service;

import com.foodexpiry.config.AppProperties;
import com.foodexpiry.dto.AuthDtos.*;
import com.foodexpiry.dto.UserDtos.UserResponse;
import com.foodexpiry.entity.Category;
import com.foodexpiry.entity.User;
import com.foodexpiry.exception.BadRequestException;
import com.foodexpiry.exception.ConflictException;
import com.foodexpiry.repository.CategoryRepository;
import com.foodexpiry.repository.UserRepository;
import com.foodexpiry.security.AppUserDetails;
import com.foodexpiry.security.GoogleTokenVerifier;
import com.foodexpiry.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    static final List<String> DEFAULT_CATEGORIES = List.of(
            "Dairy", "Fruits", "Vegetables", "Meat & Seafood",
            "Bakery", "Packaged Foods", "Beverages", "Frozen");

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final GoogleTokenVerifier googleVerifier;

    public AuthService(UserRepository userRepository, CategoryRepository categoryRepository,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService, AppProperties properties, GoogleTokenVerifier googleVerifier) {
        this.googleVerifier = googleVerifier;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setPhone(PhoneNumbers.normalize(req.phone(), properties.phone().defaultCountryCode()));
        user.setExpiryThresholdDays(properties.expiry().defaultThresholdDays());
        user = userRepository.save(user);

        for (String name : DEFAULT_CATEGORIES) {
            categoryRepository.save(new Category(name, user));
        }
        return new AuthResponse(jwtService.generateToken(AppUserDetails.from(user)), UserResponse.from(user));
    }

    /**
     * Sign in with Google: logs in the account with that email, or creates one.
     * New Google accounts have no usable password until the user sets one on the Profile page.
     */
    @Transactional
    public AuthResponse googleLogin(GoogleLoginRequest req) {
        GoogleTokenVerifier.GoogleUser google = googleVerifier.verify(req.credential());
        if (!google.emailVerified()) {
            throw new BadRequestException("Your Google email address is not verified");
        }
        String email = google.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setName(google.name().length() > 100 ? google.name().substring(0, 100) : google.name());
            u.setEmail(email);
            u.setPassword(passwordEncoder.encode(UUID.randomUUID().toString())); // unusable random password
            u.setLocalPassword(false);
            u.setExpiryThresholdDays(properties.expiry().defaultThresholdDays());
            User saved = userRepository.save(u);
            DEFAULT_CATEGORIES.forEach(name -> categoryRepository.save(new Category(name, saved)));
            return saved;
        });
        return new AuthResponse(jwtService.generateToken(AppUserDetails.from(user)), UserResponse.from(user));
    }

    public AuthConfig config() {
        return new AuthConfig(properties.brand().name(), googleVerifier.clientId());
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        // Throws BadCredentialsException (-> 401) on a wrong email or password.
        var auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password()));
        AppUserDetails principal = (AppUserDetails) auth.getPrincipal();
        User user = userRepository.findById(principal.getId()).orElseThrow();
        return new AuthResponse(jwtService.generateToken(principal), UserResponse.from(user));
    }
}
