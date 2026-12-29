package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.Optional;

public record TaskRecurrence(RecurrenceKind kind, Optional<Interval> interval, boolean quietAtNight) {

    public TaskRecurrence {
        if (kind == null || interval == null || (kind == RecurrenceKind.NONE) == interval.isPresent()) {
            throw new InvalidOrganizerValueException("organizer.validation.recurrence");
        }
        if (quietAtNight && !interval.filter(Interval::countsHours).isPresent()) {
            throw new InvalidOrganizerValueException("organizer.validation.quietAtNight");
        }
    }

    public TaskRecurrence(RecurrenceKind kind, Optional<Interval> interval) {
        this(kind, interval, false);
    }

    public boolean repeats() {
        return kind != RecurrenceKind.NONE;
    }

    public boolean keepsSchedule() {
        return kind == RecurrenceKind.FIXED && !countsHours();
    }

    public boolean keepsHours() {
        return kind == RecurrenceKind.FIXED && countsHours();
    }

    public boolean countsHours() {
        return interval.filter(Interval::countsHours).isPresent();
    }
}
