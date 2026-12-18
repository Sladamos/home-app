package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;

public record TaskSchedule(LocalDate scheduledOn, int dayOfMonth) {

    private static final int LAST_DAY_OF_LONGEST_MONTH = 31;

    public TaskSchedule {
        if (scheduledOn == null || dayOfMonth < 1 || dayOfMonth > LAST_DAY_OF_LONGEST_MONTH) {
            throw new InvalidOrganizerValueException("organizer.validation.schedule");
        }
    }

    public TaskSchedule(LocalDate scheduledOn) {
        this(scheduledOn, scheduledOn.getDayOfMonth());
    }

    public TaskSchedule next(Interval interval) {
        LocalDate next = interval.after(scheduledOn);
        if (!interval.unit().keepsDayOfMonth()) {
            return new TaskSchedule(next, dayOfMonth);
        }
        int day = Math.min(dayOfMonth, next.lengthOfMonth());
        return new TaskSchedule(next.withDayOfMonth(day), dayOfMonth);
    }

    public TaskSchedule firstAfter(LocalDate date, Interval interval) {
        TaskSchedule next = next(interval);
        while (!next.scheduledOn().isAfter(date)) {
            next = next.next(interval);
        }
        return next;
    }
}
