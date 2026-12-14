package com.foodexpiry.service;

import com.foodexpiry.exception.BadRequestException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneNumbersTest {

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "+919876543210      | +919876543210",
            "+91 98765 43210    | +919876543210",
            "+91-98765-43210    | +919876543210",
            "9876543210         | +919876543210",
            "98765 43210        | +919876543210",
            "09876543210        | +919876543210",
            "0091 98765 43210   | +919876543210",
            "(+91) 98765.43210  | +919876543210",
            "+1 (415) 555-1234  | +14155551234",
            "+44 7700 900123    | +447700900123"
    })
    void normalizesCommonFormats(String input, String expected) {
        assertThat(PhoneNumbers.normalize(input, "+91")).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankMeansNoPhone(String input) {
        assertThat(PhoneNumbers.normalize(input, "+91")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345", "+91 98765 4321098765", "+0 98765 43210"})
    void rejectsInvalidNumbers(String input) {
        assertThatThrownBy(() -> PhoneNumbers.normalize(input, "+91"))
                .isInstanceOf(BadRequestException.class);
    }
}
