package com.sladamos.book.domain.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReadingFactorTest {

    @Test
    void shouldKeepOneDecimalPlace() {
        assertThat(new ReadingFactor("1.25").value()).isEqualTo(new BigDecimal("1.3"));
        assertThat(new ReadingFactor("2")).isEqualTo(new ReadingFactor("2.0"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.04", "3.1"})
    void shouldRejectFactorOutsideRange(String value) {
        assertThatThrownBy(() -> new ReadingFactor(value))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.readingFactor");
    }
}
