package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record EquipmentId(UUID value) {

    public EquipmentId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.equipmentId");
        }
    }
}
