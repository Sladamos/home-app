package com.sladamos.finance.domain.recurring;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class MonthlyScheduleTest {

    @Test
    void comesBackToTheLastDayAfterAShorterMonth() {
        MonthlyRhythm lastDay = new MonthlyRhythm(LocalDate.of(2027, 2, 1), 31);
        LocalDate first = lastDay.firstDateSince(YearMonth.of(2027, 2));
        MonthlySchedule february = new MonthlySchedule(lastDay, first);

        MonthlySchedule march = february.afterBooking();

        assertThat(first).isEqualTo(LocalDate.of(2027, 2, 28));
        assertThat(march.nextDate()).isEqualTo(LocalDate.of(2027, 3, 31));
    }

    @Test
    void waitsForTheNextMonthWhenTheDayHasPassed() {
        MonthlyRhythm rhythm = new MonthlyRhythm(LocalDate.of(2026, 12, 13), 10);

        assertThat(rhythm.firstDateSince(YearMonth.of(2026, 12))).isEqualTo(LocalDate.of(2027, 1, 10));
    }

    @Test
    void startsOnTheStartDateItself() {
        MonthlyRhythm rhythm = new MonthlyRhythm(LocalDate.of(2026, 12, 13), 13);

        assertThat(rhythm.firstDateSince(YearMonth.of(2026, 12))).isEqualTo(LocalDate.of(2026, 12, 13));
    }
}
