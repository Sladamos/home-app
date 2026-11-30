package com.sladamos.book.domain.copy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReturnDateTest {

    private static final Clock NOVEMBER_30 = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    @ParameterizedTest
    @ValueSource(strings = {"2026-11-30", "2026-11-29", "1999-01-01"})
    void shouldAcceptTodayAndPastDates(String date) {
        LocalDate value = LocalDate.parse(date);

        assertThat(new ReturnDate(value, NOVEMBER_30).value()).isEqualTo(value);
    }

    @Test
    void shouldRejectFutureDate() {
        assertThatThrownBy(() -> new ReturnDate(LocalDate.parse("2026-12-01"), NOVEMBER_30))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.returnDate");
    }

    @Test
    void shouldRejectMissingDate() {
        assertThatThrownBy(() -> new ReturnDate(null, NOVEMBER_30)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldCompareByDate() {
        assertThat(new ReturnDate(LocalDate.parse("2020-05-01"), NOVEMBER_30))
                .isEqualTo(new ReturnDate(LocalDate.parse("2020-05-01"), NOVEMBER_30));
    }

    @Test
    void shouldDifferForOtherDatesAndPrintIsoDate() {
        ReturnDate date = new ReturnDate(LocalDate.parse("2020-05-01"), NOVEMBER_30);

        assertThat(date).isNotEqualTo(new ReturnDate(LocalDate.parse("2020-05-02"), NOVEMBER_30));
        assertThat(date).isNotEqualTo(LocalDate.parse("2020-05-01"));
        assertThat(date).hasSameHashCodeAs(new ReturnDate(LocalDate.parse("2020-05-01"), NOVEMBER_30));
        assertThat(date).hasToString("2020-05-01");
    }
}
