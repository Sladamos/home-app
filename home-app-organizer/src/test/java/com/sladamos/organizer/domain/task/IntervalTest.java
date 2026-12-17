package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class IntervalTest {

    @Test
    void addsItselfToADate() {
        LocalDate doneOn = LocalDate.of(2026, 12, 17);

        assertThat(new Interval(10, PeriodUnit.DAY).after(doneOn)).isEqualTo(LocalDate.of(2026, 12, 27));
        assertThat(new Interval(1, PeriodUnit.WEEK).after(doneOn)).isEqualTo(LocalDate.of(2026, 12, 24));
        assertThat(new Interval(3, PeriodUnit.MONTH).after(doneOn)).isEqualTo(LocalDate.of(2027, 3, 17));
        assertThat(new Interval(1, PeriodUnit.YEAR).after(doneOn)).isEqualTo(LocalDate.of(2027, 12, 17));
    }

    @Test
    void endsAMonthLaterOnTheLastDayWhenTheDayIsMissing() {
        LocalDate doneOn = LocalDate.of(2027, 1, 31);

        assertThat(new Interval(1, PeriodUnit.MONTH).after(doneOn)).isEqualTo(LocalDate.of(2027, 2, 28));
    }

    @Test
    void refusesNothingAndTooMuch() {
        assertThatThrownBy(() -> new Interval(0, PeriodUnit.DAY)).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new Interval(1000, PeriodUnit.DAY))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new Interval(1, null)).isInstanceOf(InvalidOrganizerValueException.class);
    }
}
