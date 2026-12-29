package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.QuietHours;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskQuietNightTest {

    private static final TaskId ID = new TaskId(UUID.randomUUID());
    private static final TaskDetails DETAILS =
            new TaskDetails(new TaskTitle("Krople do oczu"), new TaskDescription(""));
    private static final Interval THREE_HOURS = new Interval(3, PeriodUnit.HOUR);
    private static final LocalDate DECEMBER_29 = LocalDate.of(2026, 12, 29);
    private static final QuietHours NIGHT = new QuietHours(true, LocalTime.of(21, 0), LocalTime.of(8, 0));
    private static final QuietHours NO_NIGHT = new QuietHours(false, LocalTime.of(21, 0), LocalTime.of(8, 0));

    @Test
    void comesBackInTheMorningInsteadOfAtNight() {
        Task task = task(dueAt(20, 0), RecurrenceKind.FIXED, true);

        Task next = task.completed(new DoneMoment(DECEMBER_29.atTime(20, 5), NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_29.plusDays(1), Optional.of(LocalTime.of(8, 0))));
    }

    @Test
    void keepsTheDayHoursOfTheSeries() {
        Task task = task(dueAt(14, 0), RecurrenceKind.FIXED, true);

        Task next = task.completed(new DoneMoment(DECEMBER_29.atTime(14, 10), NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_29, Optional.of(LocalTime.of(17, 0))));
    }

    @Test
    void waitsForTheMorningAfterBeingDoneLateInTheEvening() {
        Task task = task(dueAt(17, 0), RecurrenceKind.AFTER_DONE, true);

        Task next = task.completed(new DoneMoment(DECEMBER_29.atTime(19, 30), NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_29.plusDays(1), Optional.of(LocalTime.of(8, 0))));
    }

    @Test
    void comesBackAtNightWithoutTheSwitch() {
        Task task = task(dueAt(20, 0), RecurrenceKind.FIXED, false);

        Task next = task.completed(new DoneMoment(DECEMBER_29.atTime(20, 5), NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_29, Optional.of(LocalTime.of(23, 0))));
    }

    @Test
    void comesBackAtNightWhenTheNightIsOff() {
        Task task = task(dueAt(20, 0), RecurrenceKind.FIXED, true);

        Task next = task.completed(new DoneMoment(DECEMBER_29.atTime(20, 5), NO_NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_29, Optional.of(LocalTime.of(23, 0))));
    }

    @Test
    void keepsAnHourChosenAtNight() {
        Task task = task(dueAt(20, 0), RecurrenceKind.FIXED, true);
        TaskDue chosen = new TaskDue(DECEMBER_29, Optional.of(LocalTime.of(23, 30)));

        Task next = task.completed(
                new DoneMoment(DECEMBER_29.atTime(20, 5), NIGHT),
                new NextDue(NextDueChoice.CHOSEN, Optional.of(chosen)));

        assertThat(next.timing().due()).contains(chosen);
    }

    @Test
    void proposesTheMorningAsTheNextTime() {
        Task task = task(dueAt(20, 0), RecurrenceKind.FIXED, true);

        assertThat(task.proposedNextDue(new DoneMoment(DECEMBER_29.atTime(20, 5), NIGHT)))
                .contains(new TaskDue(DECEMBER_29.plusDays(1), Optional.of(LocalTime.of(8, 0))));
    }

    @Test
    void keepsTheNightOnlyForTasksRepeatedByTheHour() {
        Interval everyDay = new Interval(1, PeriodUnit.DAY);

        assertThatThrownBy(() -> new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(everyDay), true))
                .isInstanceOf(InvalidOrganizerValueException.class)
                .hasMessageContaining("organizer.validation.quietAtNight");
        assertThatThrownBy(() -> new TaskRecurrence(RecurrenceKind.NONE, Optional.empty(), true))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThat(new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(everyDay)).quietAtNight())
                .isFalse();
    }

    private Task task(Optional<TaskDue> due, RecurrenceKind kind, boolean quietAtNight) {
        TaskRecurrence recurrence = new TaskRecurrence(kind, Optional.of(THREE_HOURS), quietAtNight);
        return new Task(ID, DETAILS, new TaskTiming(due, recurrence, Optional.empty()));
    }

    private Optional<TaskDue> dueAt(int hour, int minute) {
        return Optional.of(new TaskDue(DECEMBER_29, Optional.of(LocalTime.of(hour, minute))));
    }

    private NextDue scheduled() {
        return new NextDue(NextDueChoice.SCHEDULE, Optional.empty());
    }
}
