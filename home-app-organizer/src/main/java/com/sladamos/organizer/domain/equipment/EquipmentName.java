package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record EquipmentName(String value) {

    public static final int MAX_LENGTH = 200;

    public EquipmentName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.equipmentName");
        }
    }
}
