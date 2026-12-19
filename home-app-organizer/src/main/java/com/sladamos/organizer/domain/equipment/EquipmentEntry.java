package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;

public record EquipmentEntry(EquipmentEntryId id, EquipmentId equipmentId, LocalDate day, EntryText text) {

    public EquipmentEntry {
        if (day == null) {
            throw new InvalidOrganizerValueException("organizer.validation.entryDay");
        }
    }

    public boolean belongsTo(EquipmentId owner) {
        return equipmentId.equals(owner);
    }
}
