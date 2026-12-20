package com.sladamos.organizer.domain.checklist;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record ChecklistName(String value) {

    public static final int MAX_LENGTH = 100;

    public ChecklistName {
        value = value == null ? "" : value.replaceAll("\\s+", " ").strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.checklistName");
        }
    }
}
