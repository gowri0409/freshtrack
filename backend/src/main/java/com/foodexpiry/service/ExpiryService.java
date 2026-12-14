package com.foodexpiry.service;

import com.foodexpiry.entity.ExpiryStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Pure expiry logic: remaining days and status classification.
 * <ul>
 *   <li>EXPIRED: the expiry date is in the past.</li>
 *   <li>EXPIRING_SOON: expires today or within {@code thresholdDays} days.</li>
 *   <li>FRESH: everything else.</li>
 * </ul>
 */
@Service
public class ExpiryService {

    private final Clock clock;

    public ExpiryService(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public long daysRemaining(LocalDate expiryDate) {
        return ChronoUnit.DAYS.between(today(), expiryDate);
    }

    public ExpiryStatus classify(LocalDate expiryDate, int thresholdDays) {
        long days = daysRemaining(expiryDate);
        if (days < 0) {
            return ExpiryStatus.EXPIRED;
        }
        if (days <= thresholdDays) {
            return ExpiryStatus.EXPIRING_SOON;
        }
        return ExpiryStatus.FRESH;
    }
}
