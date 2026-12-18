package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record TaskTitle(String value) {

    public static final int MAX_LENGTH = 200;

    public TaskTitle {
        if (value == null || value.isBlank()) {
            throw new InvalidOrganizerValueException("organizer.validation.title");
        }
        value = value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.title");
        }
    }
}
