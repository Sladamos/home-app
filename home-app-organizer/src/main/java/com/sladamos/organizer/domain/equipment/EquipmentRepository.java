package com.sladamos.organizer.domain.equipment;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository {

    List<Equipment> all();

    List<Equipment> active();

    List<Equipment> trashed();

    Optional<Equipment> findById(EquipmentId id);

    Equipment get(EquipmentId id);

    void save(Equipment equipment);

    void remove(EquipmentId id);
}
