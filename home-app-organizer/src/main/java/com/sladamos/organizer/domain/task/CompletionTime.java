package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.Instant;
import java.time.LocalDate;

public record CompletionTime(LocalDate doneOn, Instant recordedAt) {

    public CompletionTime {
        if (doneOn == null || recordedAt == null) {
            throw new InvalidOrganizerValueException("organizer.validation.doneOn");
        }
    }
}
