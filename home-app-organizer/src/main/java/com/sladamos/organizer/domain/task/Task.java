package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import com.sladamos.organizer.domain.reminder.ReminderMoment;
import java.time.LocalDate;
import java.time.LocalDateTime;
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

    public Optional<TaskDue> proposedNextDue(DoneMoment done) {
        if (!timing.recurrence().repeats()) {
            return Optional.empty();
        }
        return scheduledPlace(done).due();
    }

    public Task completed(DoneMoment done, NextDue next) {
        requireOutsideTrash();
        if (state.finished()) {
            throw new OrganizerRuleViolationException("organizer.task.finished");
        }
        if (!timing.recurrence().repeats()) {
            return new Task(id, details, timing, new TaskState(state.schedule(), true));
        }
        return switch (next.choice()) {
            case SCHEDULE -> withPlace(scheduledPlace(done));
            case CHOSEN -> withChosenDue(done, next.due().orElseThrow());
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

    public Optional<LocalDateTime> waitingReminder(ReminderMoment moment) {
        return state.finished() || isInTrash() ? Optional.empty() : timing.waitingReminder(moment);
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

    private Task withChosenDue(DoneMoment done, TaskDue chosen) {
        TaskPlace scheduled = scheduledPlace(done);
        Optional<TaskSchedule> schedule =
                scheduled.schedule().isPresent() ? scheduled.schedule() : Optional.of(new TaskSchedule(chosen.date()));
        return withPlace(new TaskPlace(Optional.of(chosen), schedule));
    }

    private Task withPlace(TaskPlace place) {
        TaskTiming nextTiming = timing.withDue(place.due());
        return new Task(id, details, nextTiming, new TaskState(place.schedule(), false));
    }

    private TaskPlace scheduledPlace(DoneMoment done) {
        Interval interval = timing.recurrence().interval().orElseThrow();
        if (interval.countsHours()) {
            return placeHoursAfter(done, interval);
        }
        LocalDate doneOn = done.day();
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

    private TaskPlace placeHoursAfter(DoneMoment done, Interval interval) {
        LocalDateTime start = timing.due()
                .flatMap(TaskDue::moment)
                .filter(due -> timing.recurrence().keepsHours())
                .orElse(done.at());
        LocalDateTime counted = interval.hoursAfter(start);
        LocalDateTime next = timing.recurrence().quietAtNight() ? done.night().awakeAt(counted) : counted;
        return new TaskPlace(Optional.of(new TaskDue(next)), Optional.empty());
    }

    private TaskPlace place(LocalDate date, Optional<TaskSchedule> schedule) {
        TaskDue due =
                timing.due().map(current -> current.on(date)).orElseGet(() -> new TaskDue(date, Optional.empty()));
        return new TaskPlace(Optional.of(due), schedule);
    }
}
