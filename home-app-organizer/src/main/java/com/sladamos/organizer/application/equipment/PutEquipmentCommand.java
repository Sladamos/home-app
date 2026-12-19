package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.EquipmentDetails;
import com.sladamos.organizer.domain.equipment.EquipmentId;

public record PutEquipmentCommand(EquipmentId id, EquipmentDetails details) {}
