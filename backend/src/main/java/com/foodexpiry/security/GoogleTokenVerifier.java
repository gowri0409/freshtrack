package com.foodexpiry.security;

import com.foodexpiry.config.AppProperties;
import com.foodexpiry.exception.BadRequestException;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Set;

/**
 * Checks a "Sign in with Google" ID token: Google's signature, expiry, issuer, and that it
 * was issued for this app's client ID. Returns who signed in.
 */
@Component
public class GoogleTokenVerifier {

    private static final String GOOGLE_CERTS = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> ISSUERS = Set.of("accounts.google.com", "https://accounts.google.com");

    public record GoogleUser(String email, String name, boolean emailVerified) {}

    private final String clientId;
    private volatile JwtDecoder decoder;

    public GoogleTokenVerifier(AppProperties properties) {
        this.clientId = properties.google() == null ? null : properties.google().clientId();
    }

    public boolean isEnabled() {
        return StringUtils.hasText(clientId);
    }

    public String clientId() {
        return isEnabled() ? clientId : null;
    }

    public GoogleUser verify(String idToken) {
        if (!isEnabled()) {
            throw new BadRequestException("Google sign-in is not configured on this server");
        }
        Jwt jwt;
        try {
            jwt = decoder().decode(idToken);
        } catch (JwtException e) {
            throw new BadRequestException("Google sign-in failed: invalid or expired token");
        }
        String email = jwt.getClaimAsString("email");
        if (!StringUtils.hasText(email)) {
            throw new BadRequestException("Google account has no email address");
        }
        Boolean verified = jwt.getClaimAsBoolean("email_verified");
        String name = jwt.getClaimAsString("name");
        return new GoogleUser(email, StringUtils.hasText(name) ? name : email, Boolean.TRUE.equals(verified));
    }

    private JwtDecoder decoder() {
        if (decoder == null) {
            synchronized (this) {
                if (decoder == null) {
                    NimbusJwtDecoder d = NimbusJwtDecoder.withJwkSetUri(GOOGLE_CERTS).build();
                    d.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                            new JwtTimestampValidator(),
                            jwt -> ISSUERS.contains(jwt.getClaimAsString("iss"))
                                    ? OAuth2TokenValidatorResult.success()
                                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_issuer")),
                            jwt -> jwt.getAudience() != null && jwt.getAudience().contains(clientId)
                                    ? OAuth2TokenValidatorResult.success()
                                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_audience"))));
                    decoder = d;
                }
            }
        }
        return decoder;
    }
}
