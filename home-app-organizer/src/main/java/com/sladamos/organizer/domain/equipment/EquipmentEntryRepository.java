package com.sladamos.organizer.domain.equipment;

import java.util.List;
import java.util.Optional;

public interface EquipmentEntryRepository {

    List<EquipmentEntry> allFromNewest();

    List<EquipmentEntry> ofEquipmentFromNewest(EquipmentId equipmentId);

    Optional<EquipmentEntry> findById(EquipmentEntryId id);

    void save(EquipmentEntry entry);

    void remove(EquipmentEntryId id);
}
