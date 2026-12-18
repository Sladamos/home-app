package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TaskScheduleTest {

    @Test
    void movesMonthlyToTheSameDayOfTheNextMonth() {
        TaskSchedule schedule = new TaskSchedule(LocalDate.of(2026, 12, 15), 15);

        TaskSchedule next = schedule.next(new Interval(1, PeriodUnit.MONTH));

        assertThat(next).isEqualTo(new TaskSchedule(LocalDate.of(2027, 1, 15), 15));
    }

    @Test
    void usesTheLastDayOfAShorterMonthAndComesBackToTheThirtyFirst() {
        TaskSchedule january = new TaskSchedule(LocalDate.of(2027, 1, 31), 31);
        Interval monthly = new Interval(1, PeriodUnit.MONTH);

        TaskSchedule february = january.next(monthly);
        TaskSchedule march = february.next(monthly);

        assertThat(february.scheduledOn()).isEqualTo(LocalDate.of(2027, 2, 28));
        assertThat(march.scheduledOn()).isEqualTo(LocalDate.of(2027, 3, 31));
    }

    @Test
    void keepsTheTwentyNinthOfFebruaryOnlyInLeapYears() {
        TaskSchedule leapDay = new TaskSchedule(LocalDate.of(2028, 2, 29), 29);

        TaskSchedule next = leapDay.next(new Interval(1, PeriodUnit.YEAR));

        assertThat(next.scheduledOn()).isEqualTo(LocalDate.of(2029, 2, 28));
    }

    @Test
    void addsDaysAndWeeksWithoutLookingAtTheDayOfMonth() {
        TaskSchedule schedule = new TaskSchedule(LocalDate.of(2026, 12, 30), 30);

        TaskSchedule inTwoWeeks = schedule.next(new Interval(2, PeriodUnit.WEEK));
        TaskSchedule inThreeDays = schedule.next(new Interval(3, PeriodUnit.DAY));

        assertThat(inTwoWeeks.scheduledOn()).isEqualTo(LocalDate.of(2027, 1, 13));
        assertThat(inThreeDays.scheduledOn()).isEqualTo(LocalDate.of(2027, 1, 2));
    }

    @Test
    void findsTheFirstScheduledDayAfterADate() {
        TaskSchedule schedule = new TaskSchedule(LocalDate.of(2026, 12, 15), 15);

        TaskSchedule next = schedule.firstAfter(LocalDate.of(2027, 2, 20), new Interval(1, PeriodUnit.MONTH));

        assertThat(next.scheduledOn()).isEqualTo(LocalDate.of(2027, 3, 15));
    }

    @Test
    void startsOnTheDayItIsGiven() {
        TaskSchedule schedule = new TaskSchedule(LocalDate.of(2027, 4, 30));

        assertThat(schedule.dayOfMonth()).isEqualTo(30);
    }

    @Test
    void refusesADayOfMonthOutsideTheCalendar() {
        LocalDate date = LocalDate.of(2027, 4, 30);

        assertThatThrownBy(() -> new TaskSchedule(date, 0)).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new TaskSchedule(date, 32)).isInstanceOf(InvalidOrganizerValueException.class);
    }
}
