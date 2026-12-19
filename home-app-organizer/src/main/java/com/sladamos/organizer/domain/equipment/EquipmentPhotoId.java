package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record EquipmentPhotoId(UUID value) {

    public EquipmentPhotoId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.equipmentPhoto");
        }
    }
}
