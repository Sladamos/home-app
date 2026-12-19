package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record EquipmentDescription(String value) {

    public static final int MAX_LENGTH = 4000;

    public EquipmentDescription {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.description");
        }
    }
}
