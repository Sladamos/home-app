package com.sladamos.organizer.domain.checklist;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record ChecklistItemId(UUID value) {

    public ChecklistItemId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.checklistItem");
        }
    }
}
