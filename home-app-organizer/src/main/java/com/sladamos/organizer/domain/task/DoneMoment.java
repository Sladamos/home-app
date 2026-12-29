package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.reminder.QuietHours;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DoneMoment(LocalDateTime at, QuietHours night) {

    public DoneMoment {
        if (at == null || night == null) {
            throw new InvalidOrganizerValueException("organizer.validation.doneOn");
        }
    }

    public LocalDate day() {
        return at.toLocalDate();
    }
}
