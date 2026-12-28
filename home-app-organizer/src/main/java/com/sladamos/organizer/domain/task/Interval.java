package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.time.LocalDateTime;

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

    public LocalDateTime hoursAfter(LocalDateTime moment) {
        return moment.plusHours(count);
    }

    public boolean countsHours() {
        return unit.countsHours();
    }
}
