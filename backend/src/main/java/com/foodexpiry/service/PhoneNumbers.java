package com.foodexpiry.service;

import com.foodexpiry.exception.BadRequestException;
import org.springframework.util.StringUtils;

/**
 * Turns the ways people type phone numbers into E.164 format, e.g.
 * "+91 98765 43210", "98765-43210", "098765 43210", "0091 9876543210" -> "+919876543210".
 * Numbers without a country code get {@code defaultCountryCode}.
 */
public final class PhoneNumbers {

    private PhoneNumbers() {}

    /** @return the E.164 number, or null when the input is blank */
    public static String normalize(String raw, String defaultCountryCode) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String s = raw.trim().replaceAll("[\\s\\-().]", "");
        if (s.startsWith("00")) {
            s = "+" + s.substring(2);
        } else if (!s.startsWith("+")) {
            // National format: drop a single trunk "0", then add the default country code.
            if (s.startsWith("0")) {
                s = s.substring(1);
            }
            s = defaultCountryCode + s;
        }
        if (!s.matches("^\\+[1-9]\\d{7,14}$")) {
            throw new BadRequestException(
                    "Invalid phone number. Use a mobile number like +91 98765 43210");
        }
        return s;
    }
}
