package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.UUID;

public record EquipmentEntryId(UUID value) {

    public EquipmentEntryId {
        if (value == null) {
            throw new InvalidOrganizerValueException("organizer.validation.entryId");
        }
    }
}
