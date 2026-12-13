package com.sladamos.finance.domain.recurring;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MonthlyScheduleTest {

    @Test
    void comesBackToTheLastDayAfterAShorterMonth() {
        MonthlySchedule january = new MonthlySchedule(LocalDate.of(2027, 1, 31), 0);

        MonthlySchedule february = january.afterBooking();
        MonthlySchedule march = february.afterBooking();

        assertThat(february.nextDate()).isEqualTo(LocalDate.of(2027, 2, 28));
        assertThat(march.nextDate()).isEqualTo(LocalDate.of(2027, 3, 31));
    }

    @Test
    void goesOverTheEndOfTheYear() {
        MonthlySchedule december = new MonthlySchedule(LocalDate.of(2026, 12, 5), 0);

        assertThat(december.afterBooking().nextDate()).isEqualTo(LocalDate.of(2027, 1, 5));
    }
}
