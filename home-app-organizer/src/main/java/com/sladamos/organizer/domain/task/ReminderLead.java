package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;

public record ReminderLead(int count, PeriodUnit unit) {

    public static final int MAX_COUNT = 999;

    public ReminderLead {
        if (unit == null || unit.countsHours() || count < 0 || count > MAX_COUNT) {
            throw new InvalidOrganizerValueException("organizer.validation.reminder");
        }
    }

    public LocalDate before(LocalDate date) {
        return unit.plus(date, -count);
    }
}
