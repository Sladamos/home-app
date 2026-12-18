package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.time.LocalTime;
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

    public LocalTime reminderHour(LocalTime usualHour) {
        boolean onTheDay = reminder.filter(known -> known.lead().count() == 0).isPresent();
        return onTheDay ? due.flatMap(TaskDue::time).orElse(usualHour) : usualHour;
    }

    public boolean plansTheSameDays(TaskTiming other) {
        return day().equals(other.day()) && recurrence.equals(other.recurrence);
    }

    private Optional<LocalDate> day() {
        return due.map(TaskDue::date);
    }
}
