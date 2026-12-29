package com.sladamos.organizer.domain.task;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import com.sladamos.organizer.domain.reminder.QuietHours;
import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.reminder.ReminderSettings;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaskTest {

    private static final QuietHours NIGHT = new QuietHours();

    private static final TaskId ID = new TaskId(UUID.randomUUID());
    private static final TaskDetails DETAILS =
            new TaskDetails(new TaskTitle("Zapłacić za prąd"), new TaskDescription(""));
    private static final Interval TWO_MONTHS = new Interval(2, PeriodUnit.MONTH);
    private static final Interval TEN_DAYS = new Interval(10, PeriodUnit.DAY);
    private static final LocalDate DECEMBER_15 = LocalDate.of(2026, 12, 15);
    private static final LocalDate DECEMBER_17 = LocalDate.of(2026, 12, 17);
    private static final LocalDateTime DECEMBER_17_NOON = DECEMBER_17.atTime(12, 0);
    private static final Instant NOW = Instant.parse("2026-12-17T10:00:00Z");

    @Test
    void keepsAScheduleOnlyForAFixedRecurrenceWithADate() {
        Task fixed = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));
        Task afterDone = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.AFTER_DONE, Optional.of(TEN_DAYS)));
        Task undated = task(Optional.empty(), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        assertThat(fixed.schedule()).contains(new TaskSchedule(DECEMBER_15, 15));
        assertThat(afterDone.schedule()).isEmpty();
        assertThat(undated.schedule()).isEmpty();
    }

    @Test
    void finishesAOneOffTask() {
        Task task = task(due(DECEMBER_15), once());

        Task done = task.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        assertThat(done.finished()).isTrue();
        assertThat(done.timing().due()).isEqualTo(task.timing().due());
    }

    @Test
    void waitsInTheTrashForThirtyDays() {
        Task trashed = task(due(DECEMBER_15), once()).trashed(DECEMBER_17);

        assertThat(trashed.isInTrash()).isTrue();
        assertThat(trashed.purgedOn()).contains(LocalDate.of(2027, 1, 16));
        assertThat(trashed.isDueForPurge(LocalDate.of(2027, 1, 15))).isFalse();
        assertThat(trashed.isDueForPurge(LocalDate.of(2027, 1, 16))).isTrue();
        assertThat(task(due(DECEMBER_15), once()).isDueForPurge(DECEMBER_17)).isFalse();
    }

    @Test
    void keepsTheFirstDayInTheTrash() {
        Task trashed = task(due(DECEMBER_15), once()).trashed(DECEMBER_15);

        assertThat(trashed.trashed(DECEMBER_17).trashedOn()).contains(DECEMBER_15);
    }

    @Test
    void comesBackFromTheTrashAsItWas() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        assertThat(task.trashed(DECEMBER_17).restored()).isEqualTo(task);
    }

    @Test
    void refusesToMoveATaskInTheTrash() {
        Task trashed = task(due(DECEMBER_15), once()).trashed(DECEMBER_17);
        TaskDue due = due(DECEMBER_17).orElseThrow();

        assertThatThrownBy(() -> trashed.moved(due, MoveScope.ONCE))
                .isInstanceOf(OrganizerRuleViolationException.class);
    }

    @Test
    void refusesToFinishATaskTwice() {
        Task done = task(due(DECEMBER_15), once()).completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());
        NextDue next = scheduled();

        assertThatThrownBy(() -> done.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), next))
                .isInstanceOf(OrganizerRuleViolationException.class);
    }

    @Test
    void movesAFixedTaskToTheNextScheduledDayAndKeepsTheHour() {
        TaskDue dueWithHour = new TaskDue(DECEMBER_15, Optional.of(LocalTime.of(18, 0)));
        Task task = task(Optional.of(dueWithHour), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        Task next = task.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        assertThat(next.finished()).isFalse();
        assertThat(next.timing().due())
                .contains(new TaskDue(LocalDate.of(2027, 2, 15), Optional.of(LocalTime.of(18, 0))));
        assertThat(next.schedule()).contains(new TaskSchedule(LocalDate.of(2027, 2, 15), 15));
    }

    @Test
    void countsTheNextDateFromTheDayItWasDone() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.AFTER_DONE, Optional.of(TEN_DAYS)));

        Task next = task.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        assertThat(next.timing().due().map(TaskDue::date)).contains(LocalDate.of(2026, 12, 27));
    }

    @Test
    void proposesTheSameDateItWouldSetWhenDone() {
        Task fixed = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));
        Task oneOff = task(due(DECEMBER_15), once());

        assertThat(fixed.proposedNextDue(new DoneMoment(DECEMBER_17_NOON, NIGHT))
                        .map(TaskDue::date))
                .contains(LocalDate.of(2027, 2, 15));
        assertThat(oneOff.proposedNextDue(new DoneMoment(DECEMBER_17_NOON, NIGHT))
                        .map(TaskDue::date))
                .isEmpty();
    }

    @Test
    void keepsTheScheduleWhenMovedOnlyThisOnce() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        Task moved = task.movedOnce(new TaskDue(LocalDate.of(2026, 12, 20), Optional.empty()));
        Task next = moved.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        assertThat(moved.timing().due().map(TaskDue::date)).contains(LocalDate.of(2026, 12, 20));
        assertThat(moved.schedule()).contains(new TaskSchedule(DECEMBER_15, 15));
        assertThat(next.timing().due().map(TaskDue::date)).contains(LocalDate.of(2027, 2, 15));
    }

    @Test
    void skipsScheduledDaysThatAreNotAfterADueDateMovedFarAway() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        Task moved = task.movedOnce(new TaskDue(LocalDate.of(2027, 3, 1), Optional.empty()));
        Task next = moved.completed(new DoneMoment(LocalDate.of(2027, 3, 1).atTime(12, 0), NIGHT), scheduled());

        assertThat(next.timing().due().map(TaskDue::date)).contains(LocalDate.of(2027, 4, 15));
    }

    @Test
    void movesTheWholeScheduleToTheNewDay() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        Task moved = task.movedWithSchedule(new TaskDue(LocalDate.of(2026, 12, 18), Optional.empty()));
        Task next = moved.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        assertThat(moved.schedule()).contains(new TaskSchedule(LocalDate.of(2026, 12, 18), 18));
        assertThat(next.timing().due().map(TaskDue::date)).contains(LocalDate.of(2027, 2, 18));
    }

    @Test
    void takesAnotherDateWhenOneIsChosen() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.AFTER_DONE, Optional.of(TEN_DAYS)));
        TaskDue chosen = new TaskDue(LocalDate.of(2027, 1, 10), Optional.of(LocalTime.of(9, 30)));

        Task next = task.completed(
                new DoneMoment(DECEMBER_17_NOON, NIGHT), new NextDue(NextDueChoice.CHOSEN, Optional.of(chosen)));

        assertThat(next.timing().due()).contains(chosen);
    }

    @Test
    void keepsTheFixedScheduleWhenAnotherDateIsChosen() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));
        TaskDue chosen = new TaskDue(LocalDate.of(2027, 2, 20), Optional.empty());

        Task next = task.completed(
                new DoneMoment(DECEMBER_17_NOON, NIGHT), new NextDue(NextDueChoice.CHOSEN, Optional.of(chosen)));

        assertThat(next.timing().due()).contains(chosen);
        assertThat(next.schedule()).contains(new TaskSchedule(LocalDate.of(2027, 2, 15), 15));
    }

    @Test
    void leavesTheNextDateOpenWhenItIsNotKnownYet() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        Task next = task.completed(
                new DoneMoment(DECEMBER_17_NOON, NIGHT), new NextDue(NextDueChoice.UNDATED, Optional.empty()));

        assertThat(next.finished()).isFalse();
        assertThat(next.timing().due()).isEmpty();
        assertThat(next.schedule()).isEmpty();
    }

    @Test
    void startsAFixedScheduleFromTheDayItWasDoneWhenItHadNoDate() {
        Task undated = task(Optional.empty(), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));

        Task next = undated.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        assertThat(next.timing().due().map(TaskDue::date)).contains(LocalDate.of(2027, 2, 17));
        assertThat(next.schedule()).contains(new TaskSchedule(LocalDate.of(2027, 2, 17), 17));
    }

    @Test
    void refusesAChosenNextDateWithoutADate() {
        assertThatThrownBy(() -> new NextDue(NextDueChoice.CHOSEN, Optional.empty()))
                .isInstanceOf(InvalidOrganizerValueException.class);
    }

    @Test
    void comesBackToTheStateBeforeItWasDone() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)))
                .movedOnce(new TaskDue(LocalDate.of(2026, 12, 16), Optional.of(LocalTime.of(7, 0))));
        TaskCompletion completion =
                task.completion(new CompletionId(UUID.randomUUID()), new CompletionTime(DECEMBER_17, NOW));
        Task next = task.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        Task undone = next.undone(completion);

        assertThat(undone).isEqualTo(task);
    }

    @Test
    void opensAFinishedTaskAgainWhenItsCompletionIsUndone() {
        Task task = task(due(DECEMBER_15), once());
        TaskCompletion completion =
                task.completion(new CompletionId(UUID.randomUUID()), new CompletionTime(DECEMBER_17, NOW));
        Task done = task.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());

        assertThat(done.undone(completion)).isEqualTo(task);
    }

    @Test
    void remembersWhereTheDoneTaskWasDue() {
        TaskDue dueWithHour = new TaskDue(DECEMBER_15, Optional.of(LocalTime.of(18, 0)));
        Task task = task(Optional.of(dueWithHour), once());

        TaskCompletion completion =
                task.completion(new CompletionId(UUID.randomUUID()), new CompletionTime(DECEMBER_17, NOW));

        assertThat(completion.taskId()).isEqualTo(ID);
        assertThat(completion.due()).contains(dueWithHour);
        assertThat(completion.doneOn()).isEqualTo(DECEMBER_17);
    }

    @Test
    void keepsAMovedScheduleWhenOnlyTheTitleChanges() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)))
                .movedOnce(new TaskDue(LocalDate.of(2026, 12, 20), Optional.empty()));
        TaskDetails renamed = new TaskDetails(new TaskTitle("Prąd"), new TaskDescription("PGE"));

        Task edited = task.edited(renamed, task.timing());

        assertThat(edited.details()).isEqualTo(renamed);
        assertThat(edited.schedule()).contains(new TaskSchedule(DECEMBER_15, 15));
    }

    @Test
    void keepsAMovedScheduleWhenOnlyTheHourChanges() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)))
                .movedOnce(new TaskDue(LocalDate.of(2026, 12, 20), Optional.empty()));
        TaskDue withHour = new TaskDue(LocalDate.of(2026, 12, 20), Optional.of(LocalTime.of(18, 0)));
        TaskTiming later = task.timing().withDue(Optional.of(withHour));

        Task edited = task.edited(DETAILS, later);

        assertThat(edited.timing().due()).contains(withHour);
        assertThat(edited.schedule()).contains(new TaskSchedule(DECEMBER_15, 15));
    }

    @Test
    void startsTheScheduleAgainFromANewDueDate() {
        Task task = task(due(DECEMBER_15), new TaskRecurrence(RecurrenceKind.FIXED, Optional.of(TWO_MONTHS)));
        TaskTiming changed = new TaskTiming(
                due(LocalDate.of(2027, 1, 31)),
                task.timing().recurrence(),
                task.timing().reminder());

        Task edited = task.edited(DETAILS, changed);

        assertThat(edited.schedule()).contains(new TaskSchedule(LocalDate.of(2027, 1, 31), 31));
    }

    @Test
    void remindsOnlyWhileItIsOpenAndHasADate() {
        TaskReminder reminder = new TaskReminder(new ReminderLead(2, PeriodUnit.DAY), Optional.empty());
        Task task = new Task(ID, DETAILS, new TaskTiming(due(DECEMBER_17), once(), Optional.of(reminder)));
        Task undated = new Task(ID, DETAILS, new TaskTiming(Optional.empty(), once(), Optional.of(reminder)));
        Task done = task.completed(new DoneMoment(DECEMBER_17_NOON, NIGHT), scheduled());
        ReminderSettings settings = new ReminderSettings(LocalTime.of(8, 0), true);
        ReminderMoment noon = new ReminderMoment(DECEMBER_17.atTime(12, 0), settings);

        assertThat(task.waitingReminder(noon))
                .contains(LocalDate.of(2026, 12, 15).atTime(8, 0));
        assertThat(undated.waitingReminder(noon)).isEmpty();
        assertThat(done.waitingReminder(noon)).isEmpty();
    }

    @Test
    void refusesARecurrenceWithoutAnIntervalAndAOneOffWithOne() {
        Optional<Interval> none = Optional.empty();
        Optional<Interval> some = Optional.of(TEN_DAYS);

        assertThatThrownBy(() -> new TaskRecurrence(RecurrenceKind.FIXED, none))
                .isInstanceOf(InvalidOrganizerValueException.class);
        assertThatThrownBy(() -> new TaskRecurrence(RecurrenceKind.NONE, some))
                .isInstanceOf(InvalidOrganizerValueException.class);
    }

    private Task task(Optional<TaskDue> due, TaskRecurrence recurrence) {
        return new Task(ID, DETAILS, new TaskTiming(due, recurrence, Optional.empty()));
    }

    private Optional<TaskDue> due(LocalDate date) {
        return Optional.of(new TaskDue(date, Optional.empty()));
    }

    private TaskRecurrence once() {
        return new TaskRecurrence(RecurrenceKind.NONE, Optional.empty());
    }

    private NextDue scheduled() {
        return new NextDue(NextDueChoice.SCHEDULE, Optional.empty());
    }
}
