package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.ReminderMoment;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public record TaskTiming(Optional<TaskDue> due, TaskRecurrence recurrence, Optional<TaskReminder> reminder) {

    public TaskTiming {
        if (due == null || recurrence == null || reminder == null) {
            throw new InvalidOrganizerValueException("organizer.validation.timing");
        }
    }

    public TaskTiming withDue(Optional<TaskDue> newDue) {
        return new TaskTiming(newDue, recurrence, reminder);
    }

    public Optional<LocalDateTime> waitingReminder(ReminderMoment moment) {
        return due.flatMap(known -> reminder.flatMap(chosen -> chosen.waiting(known, moment)));
    }

    public void requireHourForReminder() {
        boolean needsHour = reminder.map(TaskReminder::start)
                .filter(ReminderStart::needsHourOfTask)
                .isPresent();
        boolean hasNoHour = due.filter(known -> known.time().isEmpty()).isPresent();
        if (needsHour && hasNoHour) {
            throw new InvalidOrganizerValueException("organizer.validation.reminderHourOfTask");
        }
    }

    public void requireHourForHours() {
        boolean hasNoHour = due.filter(known -> known.time().isEmpty()).isPresent();
        if (recurrence.countsHours() && hasNoHour) {
            throw new InvalidOrganizerValueException("organizer.validation.recurrenceHourOfTask");
        }
    }

    public boolean plansTheSameDays(TaskTiming other) {
        return day().equals(other.day()) && recurrence.equals(other.recurrence);
    }

    private Optional<LocalDate> day() {
        return due.map(TaskDue::date);
    }
}
