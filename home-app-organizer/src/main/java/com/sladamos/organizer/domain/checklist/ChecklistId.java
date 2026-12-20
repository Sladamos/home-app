package com.sladamos.organizer.domain.checklist;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record ChecklistId(UUID value) {

    public ChecklistId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.checklistId");
        }
    }
}
