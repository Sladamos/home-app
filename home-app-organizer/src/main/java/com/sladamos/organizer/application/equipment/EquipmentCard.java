package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.ManualName;
import java.util.List;
import java.util.Optional;

public record EquipmentCard(Equipment equipment, List<EquipmentEntry> entries, Optional<ManualName> manualName) {}
