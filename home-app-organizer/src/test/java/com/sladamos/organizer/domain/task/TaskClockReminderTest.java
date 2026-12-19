package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.QuietHours;
import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskClockReminderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);
    private static final LocalTime FOUR_IN_THE_AFTERNOON = LocalTime.of(16, 0);
    private static final ReminderLead ON_THE_DAY = new ReminderLead(0, PeriodUnit.DAY);
    private static final ReminderStart THREE_HOURS_BEFORE = new ReminderStart(180);
    private static final ReminderRepeat NEVER = new ReminderRepeat(Optional.empty(), Optional.empty());
    private static final ReminderRepeat EVERY_HOUR = new ReminderRepeat(Optional.empty(), Optional.of(60));
    private static final QuietHours NO_QUIET_HOURS = new QuietHours(false, LocalTime.of(22, 0), LocalTime.of(8, 0));

    @Test
    void startsSomeHoursBeforeTheHourOfTheTask() {
        Task task = dueAtFour(new TaskReminder(THREE_HOURS_BEFORE, NEVER));

        assertThat(waiting(task, TODAY.atTime(12, 59))).isEmpty();
        assertThat(waiting(task, TODAY.atTime(13, 0))).contains(TODAY.atTime(13, 0));
        assertThat(waiting(task, TODAY.atTime(19, 0))).contains(TODAY.atTime(13, 0));
    }

    @Test
    void startsOnTheDayBeforeWhenTheTaskIsEarly() {
        TaskDue atOne = new TaskDue(TODAY, Optional.of(LocalTime.of(1, 0)));
        Task task = task(atOne, new TaskReminder(THREE_HOURS_BEFORE, NEVER));
        LocalDateTime evening = TODAY.minusDays(1).atTime(22, 0);

        assertThat(waiting(task, evening.minusMinutes(1))).isEmpty();
        assertThat(waiting(task, evening)).contains(evening);
    }

    @Test
    void repeatsEveryHourAlsoAfterTheTaskWasDue() {
        Task task = dueAtFour(new TaskReminder(THREE_HOURS_BEFORE, EVERY_HOUR));

        assertThat(waiting(task, TODAY.atTime(13, 59))).contains(TODAY.atTime(13, 0));
        assertThat(waiting(task, TODAY.atTime(14, 0))).contains(TODAY.atTime(14, 0));
        assertThat(waiting(task, TODAY.atTime(18, 30))).contains(TODAY.atTime(18, 0));
    }

    @Test
    void repeatsFromTheUsualHourWhenTheTaskHasNone() {
        Task task =
                task(new TaskDue(TODAY, Optional.empty()), new TaskReminder(new ReminderStart(ON_THE_DAY), EVERY_HOUR));

        assertThat(waiting(task, TODAY.atTime(7, 59))).isEmpty();
        assertThat(waiting(task, TODAY.atTime(8, 0))).contains(TODAY.atTime(8, 0));
        assertThat(waiting(task, TODAY.atTime(9, 10))).contains(TODAY.atTime(9, 0));
    }

    @Test
    void repeatsEveryHourAfterAReminderSomeDaysBefore() {
        ReminderStart twoDaysBefore = new ReminderStart(new ReminderLead(2, PeriodUnit.DAY));
        Task task = dueAtFour(new TaskReminder(twoDaysBefore, EVERY_HOUR));

        assertThat(waiting(task, TODAY.minusDays(2).atTime(10, 5)))
                .contains(TODAY.minusDays(2).atTime(10, 0));
    }

    @Test
    void doesNotRepeatAtNight() {
        Task task = dueAtFour(new TaskReminder(THREE_HOURS_BEFORE, EVERY_HOUR));

        assertThat(waiting(task, TODAY.atTime(21, 0))).contains(TODAY.atTime(21, 0));
        assertThat(waiting(task, TODAY.atTime(22, 0))).contains(TODAY.atTime(13, 0));
        assertThat(waiting(task, TODAY.plusDays(1).atTime(7, 59))).contains(TODAY.atTime(13, 0));
        assertThat(waiting(task, TODAY.plusDays(1).atTime(8, 0)))
                .contains(TODAY.plusDays(1).atTime(8, 0));
    }

    @Test
    void doesNotCatchUpInTheMorningWithAReminderOfTheNight() {
        ReminderRepeat everyThreeHours = new ReminderRepeat(Optional.empty(), Optional.of(180));
        Task task = dueAtFour(new TaskReminder(THREE_HOURS_BEFORE, everyThreeHours));

        assertThat(waiting(task, TODAY.plusDays(1).atTime(8, 0))).contains(TODAY.atTime(19, 0));
        assertThat(waiting(task, TODAY.plusDays(1).atTime(10, 0)))
                .contains(TODAY.plusDays(1).atTime(10, 0));
    }

    @Test
    void showsTheFirstReminderAlsoAtNight() {
        TaskDue atMidnight = new TaskDue(TODAY.plusDays(1), Optional.of(LocalTime.of(2, 0)));
        Task task = task(atMidnight, new TaskReminder(THREE_HOURS_BEFORE, EVERY_HOUR));

        assertThat(waiting(task, TODAY.atTime(23, 0))).contains(TODAY.atTime(23, 0));
        assertThat(waiting(task, TODAY.plusDays(1).atTime(0, 30))).contains(TODAY.atTime(23, 0));
    }

    @Test
    void repeatsAtNightWithoutQuietHours() {
        Task task = dueAtFour(new TaskReminder(THREE_HOURS_BEFORE, EVERY_HOUR));
        LocalDateTime night = TODAY.plusDays(1).atTime(3, 0);

        assertThat(task.waitingReminder(new ReminderMoment(night, settings(NO_QUIET_HOURS))))
                .contains(night);
    }

    @Test
    void keepsTheHourOfARepeatByDays() {
        ReminderRepeat everyDay = new ReminderRepeat(Optional.of(1), Optional.empty());
        Task task = dueAtFour(new TaskReminder(THREE_HOURS_BEFORE, everyDay));

        assertThat(waiting(task, TODAY.plusDays(1).atTime(13, 0)))
                .contains(TODAY.plusDays(1).atTime(13, 0));
    }

    @Test
    void remindsAtTheUsualHourWhenATaskLostItsHour() {
        Task task = task(new TaskDue(TODAY, Optional.empty()), new TaskReminder(THREE_HOURS_BEFORE, NEVER));

        assertThat(waiting(task, TODAY.atTime(7, 59))).isEmpty();
        assertThat(waiting(task, TODAY.atTime(8, 0))).contains(TODAY.atTime(8, 0));
    }

    @Test
    void refusesValuesOutsideTheLimits() {
        Optional<Integer> fourMinutes = Optional.of(4);
        Optional<Integer> tooLong = Optional.of(999 * 60 + 1);
        Optional<Integer> oneDay = Optional.of(1);
        Optional<Integer> anHour = Optional.of(60);

        assertThatThrownBy(() -> new ReminderStart(0)).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new ReminderStart(999 * 60 + 1)).isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new ReminderStart(new ReminderLead(2, PeriodUnit.DAY), anHour))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new ReminderRepeat(Optional.empty(), fourMinutes))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new ReminderRepeat(Optional.empty(), tooLong))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new ReminderRepeat(oneDay, anHour)).isInstanceOf(InvalidOrganizerValueException.class);
    }

    private Optional<LocalDateTime> waiting(Task task, LocalDateTime now) {
        return task.waitingReminder(new ReminderMoment(now, settings(new QuietHours())));
    }

    private ReminderSettings settings(QuietHours quietHours) {
        return new ReminderSettings(LocalTime.of(8, 0), true, quietHours);
    }

    private Task dueAtFour(TaskReminder reminder) {
        return task(new TaskDue(TODAY, Optional.of(FOUR_IN_THE_AFTERNOON)), reminder);
    }

    private Task task(TaskDue due, TaskReminder reminder) {
        TaskDetails details = new TaskDetails(new TaskTitle("Call the garage"), new TaskDescription(""));
        TaskRecurrence once = new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
        return new Task(
                new TaskId(UUID.randomUUID()), details, new TaskTiming(Optional.of(due), once, Optional.of(reminder)));
    }
}
