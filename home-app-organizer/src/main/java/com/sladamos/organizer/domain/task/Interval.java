package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;

public record Interval(int count, PeriodUnit unit) {

    public static final int MAX_COUNT = 999;

    public Interval {
        if (unit == null || count < 1 || count > MAX_COUNT) {
            throw new InvalidOrganizerValueException("organizer.validation.interval");
        }
    }

    public LocalDate after(LocalDate date) {
        return unit.plus(date, count);
    }
}
