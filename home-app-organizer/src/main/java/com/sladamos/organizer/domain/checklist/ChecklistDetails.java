package com.sladamos.organizer.domain.checklist;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record ChecklistDetails(ChecklistName name, ChecklistKind kind) {

    public ChecklistDetails {
        if (kind == null) {
            throw new InvalidOrganizerValueException("organizer.validation.checklistKind");
        }
    }
}
