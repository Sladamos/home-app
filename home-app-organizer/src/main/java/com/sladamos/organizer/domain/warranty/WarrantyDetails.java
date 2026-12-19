package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.equipment.EquipmentId;
import java.util.Optional;

public record WarrantyDetails(
        WarrantyName name,
        WarrantyPurchase purchase,
        WarrantyDescription description,
        Optional<EquipmentId> equipmentId) {

    public WarrantyDetails(WarrantyName name, WarrantyPurchase purchase, WarrantyDescription description) {
        this(name, purchase, description, Optional.empty());
    }

    public WarrantyDetails of(Optional<EquipmentId> newEquipmentId) {
        return new WarrantyDetails(name, purchase, description, newEquipmentId);
    }
}
