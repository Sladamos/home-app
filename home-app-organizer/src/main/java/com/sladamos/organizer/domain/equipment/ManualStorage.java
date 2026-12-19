package com.sladamos.organizer.domain.equipment;

import java.util.Optional;

public interface ManualStorage {

    void store(Equipment equipment, ManualFile file);

    Optional<ManualName> nameOf(Equipment equipment);

    Optional<ManualFile> load(Equipment equipment);

    void remove(EquipmentId equipmentId);
}
