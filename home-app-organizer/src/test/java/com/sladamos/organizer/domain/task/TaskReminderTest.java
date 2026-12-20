package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TaskReminderTest {

    private static final LocalDate DUE = LocalDate.of(2026, 12, 24);

    @Test
    void startsTheGivenTimeBeforeTheDueDate() {
        TaskReminder reminder = new TaskReminder(new ReminderLead(1, PeriodUnit.WEEK), Optional.empty());

        assertThat(waitingOn(reminder, LocalDate.of(2026, 12, 17))).contains(LocalDate.of(2026, 12, 17));
    }

    @Test
    void remindsOnTheDueDayWhenTheLeadIsZero() {
        TaskReminder reminder = new TaskReminder(new ReminderLead(0, PeriodUnit.DAY), Optional.empty());

        assertThat(waitingOn(reminder, DUE)).contains(DUE);
    }

    @Test
    void saysNothingBeforeTheFirstDay() {
        TaskReminder reminder = new TaskReminder(new ReminderLead(3, PeriodUnit.DAY), Optional.of(1));

        assertThat(waitingOn(reminder, LocalDate.of(2026, 12, 20))).isEmpty();
    }

    @Test
    void remindsOnlyOnTheFirstDayWithoutRepeating() {
        TaskReminder reminder = new TaskReminder(new ReminderLead(3, PeriodUnit.DAY), Optional.empty());

        assertThat(waitingOn(reminder, LocalDate.of(2026, 12, 28))).contains(LocalDate.of(2026, 12, 21));
    }

    @Test
    void repeatsEveryFewDaysAlsoAfterTheDueDate() {
        TaskReminder reminder = new TaskReminder(new ReminderLead(5, PeriodUnit.DAY), Optional.of(2));

        assertThat(waitingOn(reminder, LocalDate.of(2026, 12, 19))).contains(LocalDate.of(2026, 12, 19));
        assertThat(waitingOn(reminder, LocalDate.of(2026, 12, 20))).contains(LocalDate.of(2026, 12, 19));
        assertThat(waitingOn(reminder, LocalDate.of(2026, 12, 21))).contains(LocalDate.of(2026, 12, 21));
        assertThat(waitingOn(reminder, LocalDate.of(2026, 12, 30))).contains(LocalDate.of(2026, 12, 29));
    }

    @Test
    void refusesARepeatOfLessThanADay() {
        ReminderLead lead = new ReminderLead(1, PeriodUnit.DAY);
        Optional<Integer> never = Optional.of(0);

        assertThatThrownBy(() -> new TaskReminder(lead, never)).isInstanceOf(InvalidOrganizerValueException.class);
    }

    @Test
    void refusesANegativeLead() {
        assertThatThrownBy(() -> new ReminderLead(-1, PeriodUnit.DAY))
                .isInstanceOf(InvalidOrganizerValueException.class);
    }

    private Optional<LocalDate> waitingOn(TaskReminder reminder, LocalDate day) {
        ReminderSettings settings = new ReminderSettings(LocalTime.of(8, 0), true);
        TaskDue due = new TaskDue(DUE, Optional.empty());
        return reminder.waiting(due, new ReminderMoment(day.atTime(12, 0), settings))
                .map(LocalDateTime::toLocalDate);
    }
}
