package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import java.util.Set;

public record PinWarrantiesCommand(EquipmentId equipmentId, Set<WarrantyId> warrantyIds) {

    public PinWarrantiesCommand {
        warrantyIds = Set.copyOf(warrantyIds);
    }
}
