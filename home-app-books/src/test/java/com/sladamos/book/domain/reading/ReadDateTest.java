package com.sladamos.book.domain.reading;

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

class ReadDateTest {

    private static final Clock NOVEMBER_30 = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    @ParameterizedTest
    @ValueSource(strings = {"2026-11-30", "2026-11-29", "1999-01-01"})
    void shouldAcceptTodayAndPastDates(String date) {
        LocalDate value = LocalDate.parse(date);

        assertThat(new ReadDate(value, NOVEMBER_30).value()).isEqualTo(value);
    }

    @Test
    void shouldRejectFutureDate() {
        assertThatThrownBy(() -> new ReadDate(LocalDate.parse("2026-12-01"), NOVEMBER_30))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.readDate");
    }

    @Test
    void shouldRejectMissingDate() {
        assertThatThrownBy(() -> new ReadDate(null, NOVEMBER_30)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldCompareByDate() {
        assertThat(new ReadDate(LocalDate.parse("2020-05-01"), NOVEMBER_30))
                .isEqualTo(new ReadDate(LocalDate.parse("2020-05-01"), NOVEMBER_30));
    }

    @Test
    void shouldDifferForOtherDatesAndPrintIsoDate() {
        ReadDate date = new ReadDate(LocalDate.parse("2020-05-01"), NOVEMBER_30);

        assertThat(date).isNotEqualTo(new ReadDate(LocalDate.parse("2020-05-02"), NOVEMBER_30));
        assertThat(date).isNotEqualTo(LocalDate.parse("2020-05-01"));
        assertThat(date).hasSameHashCodeAs(new ReadDate(LocalDate.parse("2020-05-01"), NOVEMBER_30));
        assertThat(date).hasToString("2020-05-01");
    }
}
