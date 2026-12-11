package com.sladamos.finance.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyAmountTest {

    @ParameterizedTest
    @ValueSource(longs = {1, 102517, 99_999_999_999L})
    void keepsAnAmountInCents(long cents) {
        assertThat(new MoneyAmount(cents).cents()).isEqualTo(cents);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1, 100_000_000_000L, Long.MIN_VALUE, Long.MAX_VALUE})
    void refusesNothingNegativeAndTooMuch(long cents) {
        assertThatThrownBy(() -> new MoneyAmount(cents))
                .isInstanceOf(InvalidFinanceValueException.class)
                .hasMessage("finance.validation.amount");
    }
}
