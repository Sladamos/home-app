package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.EquipmentEntryId;
import com.sladamos.organizer.domain.equipment.EquipmentId;

public record EquipmentEntryKey(EquipmentId equipmentId, EquipmentEntryId entryId) {}
