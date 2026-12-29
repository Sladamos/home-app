package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.QuietHours;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskHourlyRecurrenceTest {

    private static final QuietHours NIGHT = new QuietHours();

    private static final TaskId ID = new TaskId(UUID.randomUUID());
    private static final TaskDetails DETAILS = new TaskDetails(new TaskTitle("Leki"), new TaskDescription(""));
    private static final Interval TWELVE_HOURS = new Interval(12, PeriodUnit.HOUR);
    private static final LocalDate DECEMBER_17 = LocalDate.of(2026, 12, 17);
    private static final LocalDateTime DONE_AT = DECEMBER_17.atTime(9, 30);

    @Test
    void comesBackTwelveHoursAfterItWasDone() {
        Task task = task(dueAt(8, 0), RecurrenceKind.AFTER_DONE);

        Task next = task.completed(new DoneMoment(DONE_AT, NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_17, Optional.of(LocalTime.of(21, 30))));
        assertThat(next.finished()).isFalse();
    }

    @Test
    void keepsTheHoursOfAFixedRecurrenceAcrossMidnight() {
        Task task = task(dueAt(20, 0), RecurrenceKind.FIXED);

        Task next = task.completed(new DoneMoment(DECEMBER_17.atTime(20, 40), NIGHT), scheduled());

        assertThat(next.timing().due())
                .contains(new TaskDue(LocalDate.of(2026, 12, 18), Optional.of(LocalTime.of(8, 0))));
        assertThat(next.schedule()).isEmpty();
    }

    @Test
    void takesTheNextFixedHoursFromTheDueEvenWhenDoneLate() {
        Task task = task(dueAt(8, 0), RecurrenceKind.FIXED);

        Task next = task.completed(new DoneMoment(DECEMBER_17.atTime(23, 0), NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_17, Optional.of(LocalTime.of(20, 0))));
    }

    @Test
    void startsCountingFromWhenItWasDoneWithoutADue() {
        Task task = task(Optional.empty(), RecurrenceKind.FIXED);

        Task next = task.completed(new DoneMoment(DONE_AT, NIGHT), scheduled());

        assertThat(next.timing().due()).contains(new TaskDue(DECEMBER_17, Optional.of(LocalTime.of(21, 30))));
    }

    @Test
    void proposesTheNextDayAndHour() {
        Task task = task(dueAt(8, 0), RecurrenceKind.AFTER_DONE);

        assertThat(task.proposedNextDue(new DoneMoment(DECEMBER_17.atTime(18, 0), NIGHT)))
                .contains(new TaskDue(LocalDate.of(2026, 12, 18), Optional.of(LocalTime.of(6, 0))));
    }

    @Test
    void refusesHoursForADayWithoutAnHour() {
        TaskTiming withoutHour = timing(Optional.of(new TaskDue(DECEMBER_17, Optional.empty())));
        TaskTiming withHour = timing(dueAt(8, 0));
        TaskTiming undated = timing(Optional.empty());

        assertThatThrownBy(withoutHour::requireHourForHours)
                .isInstanceOf(InvalidOrganizerValueException.class)
                .hasMessageContaining("organizer.validation.recurrenceHourOfTask");
        assertThatNoException().isThrownBy(withHour::requireHourForHours);
        assertThatNoException().isThrownBy(undated::requireHourForHours);
    }

    @Test
    void refusesToRemindHoursEarlierAsALead() {
        assertThatThrownBy(() -> new ReminderLead(2, PeriodUnit.HOUR))
                .isInstanceOf(InvalidOrganizerValueException.class);
    }

    private Task task(Optional<TaskDue> due, RecurrenceKind kind) {
        TaskRecurrence recurrence = new TaskRecurrence(kind, Optional.of(TWELVE_HOURS));
        return new Task(ID, DETAILS, new TaskTiming(due, recurrence, Optional.empty()));
    }

    private TaskTiming timing(Optional<TaskDue> due) {
        TaskRecurrence recurrence = new TaskRecurrence(RecurrenceKind.AFTER_DONE, Optional.of(TWELVE_HOURS));
        return new TaskTiming(due, recurrence, Optional.empty());
    }

    private Optional<TaskDue> dueAt(int hour, int minute) {
        return Optional.of(new TaskDue(DECEMBER_17, Optional.of(LocalTime.of(hour, minute))));
    }

    private NextDue scheduled() {
        return new NextDue(NextDueChoice.SCHEDULE, Optional.empty());
    }
}
