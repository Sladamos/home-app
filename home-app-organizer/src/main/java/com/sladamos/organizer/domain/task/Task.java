package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.reminder.ReminderMoment;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

public record Task(TaskId id, TaskDetails details, TaskTiming timing, TaskState state) {

    private static final int DAYS_IN_TRASH = 30;

    public Task(TaskId id, TaskDetails details, TaskTiming timing) {
        this(id, details, timing, new TaskState(Optional.empty(), false));
    }

    public Task {
        boolean startsSchedule =
                state.schedule().isEmpty() && timing.recurrence().keepsSchedule();
        if (startsSchedule) {
            Optional<TaskSchedule> schedule = timing.due().map(TaskDue::date).map(TaskSchedule::new);
            state = state.withSchedule(schedule);
        }
        if (!timing.recurrence().keepsSchedule()) {
            state = state.withSchedule(Optional.empty());
        }
    }

    public Optional<TaskSchedule> schedule() {
        return state.schedule();
    }

    public boolean finished() {
        return state.finished();
    }

    public Optional<LocalDate> trashedOn() {
        return state.trashedOn();
    }

    public Optional<LocalDate> purgedOn() {
        return state.trashedOn().map(day -> day.plusDays(DAYS_IN_TRASH));
    }

    public boolean isInTrash() {
        return state.trashedOn().isPresent();
    }

    public Task trashed(LocalDate day) {
        return isInTrash() ? this : new Task(id, details, timing, state.trashed(day));
    }

    public Task restored() {
        return new Task(id, details, timing, state.restored());
    }

    public boolean isDueForPurge(LocalDate today) {
        return purgedOn().filter(day -> !day.isAfter(today)).isPresent();
    }

    public Task edited(TaskDetails newDetails, TaskTiming newTiming) {
        requireOutsideTrash();
        if (timing.plansTheSameDays(newTiming)) {
            return new Task(id, newDetails, newTiming, state);
        }
        return new Task(id, newDetails, newTiming, state.withSchedule(Optional.empty()));
    }

    public Task moved(TaskDue due, MoveScope scope) {
        requireOutsideTrash();
        return switch (scope) {
            case ONCE -> movedOnce(due);
            case SCHEDULE -> movedWithSchedule(due);
        };
    }

    public Task movedOnce(TaskDue due) {
        return new Task(id, details, timing.withDue(Optional.of(due)), state);
    }

    public Task movedWithSchedule(TaskDue due) {
        Optional<TaskSchedule> schedule = state.schedule().map(current -> new TaskSchedule(due.date()));
        return new Task(id, details, timing.withDue(Optional.of(due)), state.withSchedule(schedule));
    }

    public Optional<LocalDate> proposedNextDate(LocalDate doneOn) {
        if (!timing.recurrence().repeats()) {
            return Optional.empty();
        }
        return scheduledPlace(doneOn).due().map(TaskDue::date);
    }

    public Task completed(LocalDate doneOn, NextDue next) {
        requireOutsideTrash();
        if (state.finished()) {
            throw new OrganizerRuleViolationException("organizer.task.finished");
        }
        if (!timing.recurrence().repeats()) {
            return new Task(id, details, timing, new TaskState(state.schedule(), true));
        }
        return switch (next.choice()) {
            case SCHEDULE -> withPlace(scheduledPlace(doneOn));
            case CHOSEN -> withChosenDue(doneOn, next.due().orElseThrow());
            case UNDATED -> withPlace(new TaskPlace(Optional.empty(), Optional.empty()));
        };
    }

    public TaskCompletion completion(CompletionId completionId, CompletionTime time) {
        TaskPlace place = new TaskPlace(timing.due(), state.schedule());
        return new TaskCompletion(completionId, id, time, place);
    }

    public Task undone(TaskCompletion completion) {
        requireOutsideTrash();
        TaskTiming previousTiming = timing.withDue(completion.place().due());
        TaskState previousState = new TaskState(completion.place().schedule(), false);
        return new Task(id, details, previousTiming, previousState);
    }

    public Optional<LocalDate> reminderDay(LocalDate today) {
        if (state.finished() || isInTrash()) {
            return Optional.empty();
        }
        return timing.due()
                .flatMap(due -> timing.reminder().flatMap(reminder -> reminder.latestDay(due.date(), today)));
    }

    public Optional<LocalDateTime> waitingReminder(ReminderMoment moment) {
        LocalTime hour = timing.reminderHour(moment.usualHour());
        return reminderDay(moment.today())
                .map(day -> day.atTime(hour))
                .filter(planned -> !planned.isAfter(moment.now()))
                .filter(planned -> planned.toLocalDate().equals(moment.today()) || moment.isAfterUsualHour());
    }

    public boolean isOverdue(LocalDate today) {
        boolean waits = !state.finished() && !isInTrash();
        return waits && timing.due().filter(due -> due.date().isBefore(today)).isPresent();
    }

    private void requireOutsideTrash() {
        if (isInTrash()) {
            throw new OrganizerRuleViolationException("organizer.task.inTrash");
        }
    }

    private Task withChosenDue(LocalDate doneOn, TaskDue chosen) {
        TaskPlace scheduled = scheduledPlace(doneOn);
        Optional<TaskSchedule> schedule =
                scheduled.schedule().isPresent() ? scheduled.schedule() : Optional.of(new TaskSchedule(chosen.date()));
        return withPlace(new TaskPlace(Optional.of(chosen), schedule));
    }

    private Task withPlace(TaskPlace place) {
        TaskTiming nextTiming = timing.withDue(place.due());
        return new Task(id, details, nextTiming, new TaskState(place.schedule(), false));
    }

    private TaskPlace scheduledPlace(LocalDate doneOn) {
        Interval interval = timing.recurrence().interval().orElseThrow();
        Optional<TaskSchedule> schedule = state.schedule();
        if (timing.recurrence().keepsSchedule() && schedule.isPresent()) {
            LocalDate currentDue = timing.due().map(TaskDue::date).orElse(doneOn);
            TaskSchedule next = schedule.get().firstAfter(currentDue, interval);
            return place(next.scheduledOn(), Optional.of(next));
        }
        LocalDate nextDate = interval.after(doneOn);
        Optional<TaskSchedule> started =
                timing.recurrence().keepsSchedule() ? Optional.of(new TaskSchedule(nextDate)) : Optional.empty();
        return place(nextDate, started);
    }

    private TaskPlace place(LocalDate date, Optional<TaskSchedule> schedule) {
        TaskDue due =
                timing.due().map(current -> current.on(date)).orElseGet(() -> new TaskDue(date, Optional.empty()));
        return new TaskPlace(Optional.of(due), schedule);
    }
}
