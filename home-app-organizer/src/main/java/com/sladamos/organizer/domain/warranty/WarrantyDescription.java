package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record WarrantyDescription(String value) {

    public static final int MAX_LENGTH = 4000;

    public WarrantyDescription {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.description");
        }
    }
}
