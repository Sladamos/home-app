package com.sladamos.book.domain.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.Year;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AwardPeriodTest {

    @Test
    void shouldNameMonthAndYear() {
        assertThat(new AwardPeriod(YearMonth.of(2026, 3)).key()).isEqualTo("2026-03");
        assertThat(new AwardPeriod(Year.of(2026)).key()).isEqualTo("2026");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "26", "2026-3", "marzec"})
    void shouldRejectOtherKeys(String key) {
        assertThatThrownBy(() -> new AwardPeriod(key))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.awardPeriod");
    }
}
