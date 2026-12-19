package com.sladamos.organizer.domain.contents;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.warranty.Warranty;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record EquipmentContents(List<Equipment> equipment, List<EquipmentEntry> entries) {

    public EquipmentContents {
        equipment = List.copyOf(equipment);
        entries = List.copyOf(entries);
        Set<EquipmentId> equipmentIds = equipment.stream().map(Equipment::id).collect(Collectors.toSet());
        boolean allKnown = entries.stream().map(EquipmentEntry::equipmentId).allMatch(equipmentIds::contains);
        if (!allKnown) {
            throw new InvalidOrganizerValueException("organizer.validation.contents");
        }
    }

    public boolean hasEquipmentOf(Warranty warranty) {
        return warranty.details()
                .equipmentId()
                .filter(id -> equipment.stream().map(Equipment::id).noneMatch(id::equals))
                .isEmpty();
    }
}
