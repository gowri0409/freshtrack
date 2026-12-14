package com.foodexpiry.service;

import com.foodexpiry.entity.ExpiryStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class ExpiryServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private final ExpiryService service = new ExpiryService(
            Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    @ParameterizedTest(name = "{0} days from today with threshold 3 -> {1}")
    @CsvSource({
            "-5, EXPIRED",
            "-1, EXPIRED",
            "0, EXPIRING_SOON",
            "1, EXPIRING_SOON",
            "3, EXPIRING_SOON",
            "4, FRESH",
            "30, FRESH"
    })
    void classifiesByRemainingDays(int offset, ExpiryStatus expected) {
        assertThat(service.classify(TODAY.plusDays(offset), 3)).isEqualTo(expected);
    }

    @Test
    void countsRemainingDays() {
        assertThat(service.daysRemaining(TODAY.plusDays(7))).isEqualTo(7);
        assertThat(service.daysRemaining(TODAY.minusDays(2))).isEqualTo(-2);
    }

    @Test
    void respectsCustomThreshold() {
        assertThat(service.classify(TODAY.plusDays(6), 7)).isEqualTo(ExpiryStatus.EXPIRING_SOON);
        assertThat(service.classify(TODAY.plusDays(6), 2)).isEqualTo(ExpiryStatus.FRESH);
    }
}
