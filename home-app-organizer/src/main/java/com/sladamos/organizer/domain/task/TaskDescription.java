package com.sladamos.organizer.domain.task;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record TaskDescription(String value) {

    public static final int MAX_LENGTH = 4000;

    public TaskDescription {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.description");
        }
    }
}
