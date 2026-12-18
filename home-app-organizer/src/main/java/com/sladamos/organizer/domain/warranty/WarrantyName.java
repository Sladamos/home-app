package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record WarrantyName(String value) {

    public static final int MAX_LENGTH = 200;

    public WarrantyName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.warrantyName");
        }
    }
}
