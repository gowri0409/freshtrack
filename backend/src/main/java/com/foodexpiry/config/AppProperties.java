package com.foodexpiry.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Expiry expiry, Notifications notifications, Phone phone,
                            Brand brand, Google google) {

    /**
     * @param name   shown as the email sender name and in messages, e.g. "FreshTrack"
     * @param appUrl where the web app is opened; used for buttons/links in emails
     */
    public record Brand(String name, String appUrl) {}

    /** OAuth client ID from Google Cloud Console; blank = "Sign in with Google" is off. */
    public record Google(String clientId) {}

    /** Country code added to phone numbers typed without one, e.g. "+91". */
    public record Phone(String defaultCountryCode) {}

    public record Jwt(String secret, long expirationMs) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Expiry(int defaultThresholdDays) {}

    /**
     * @param quietStartHour scheduled alerts are not sent from this hour (0-23, server time) ...
     * @param quietEndHour   ... until this hour. Equal values switch quiet hours off.
     */
    public record Notifications(String cron, Email email, int quietStartHour, int quietEndHour) {

        public boolean isQuietAt(int hour) {
            if (quietStartHour == quietEndHour) return false;
            return quietStartHour < quietEndHour
                    ? hour >= quietStartHour && hour < quietEndHour
                    : hour >= quietStartHour || hour < quietEndHour; // wraps past midnight, e.g. 22 -> 7
        }
    }

    public record Email(boolean enabled, String from) {}
}
