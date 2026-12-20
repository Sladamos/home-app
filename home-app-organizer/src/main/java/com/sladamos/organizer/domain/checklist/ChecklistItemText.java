package com.sladamos.organizer.domain.checklist;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record ChecklistItemText(String value) {

    public static final int MAX_LENGTH = 200;

    public ChecklistItemText {
        value = value == null ? "" : value.replaceAll("\\s+", " ").strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.checklistItem");
        }
    }
}
