package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.task.ReminderLead;
import java.time.LocalDate;
import java.util.Optional;

public record WarrantyTerm(LocalDate validUntil, Optional<ReminderLead> reminder) {

    public WarrantyTerm {
        if (validUntil == null || reminder == null) {
            throw new InvalidOrganizerValueException("organizer.validation.validUntil");
        }
    }

    public Optional<LocalDate> reminderDay() {
        return reminder.map(lead -> lead.before(validUntil));
    }
}
