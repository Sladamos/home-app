package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record EquipmentModel(String name, String serialNumber) {

    public static final int MAX_LENGTH = 200;

    public EquipmentModel {
        name = name == null ? "" : name.strip();
        serialNumber = serialNumber == null ? "" : serialNumber.strip();
        if (name.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.equipmentModel");
        }
        if (serialNumber.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.serialNumber");
        }
    }
}
