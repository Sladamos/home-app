package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

public record TaskDue(LocalDate date, Optional<LocalTime> time) {

    public TaskDue {
        if (date == null || time == null) {
            throw new InvalidOrganizerValueException("organizer.validation.due");
        }
        time = time.map(hour -> hour.withSecond(0).withNano(0));
    }

    public TaskDue(LocalDateTime moment) {
        this(moment.toLocalDate(), Optional.of(moment.toLocalTime()));
    }

    public Optional<LocalDateTime> moment() {
        return time.map(date::atTime);
    }

    public TaskDue on(LocalDate otherDate) {
        return new TaskDue(otherDate, time);
    }
}
