package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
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

    public boolean plansTheSameDays(TaskTiming other) {
        return due.equals(other.due) && recurrence.equals(other.recurrence);
    }
}
