package com.sladamos.organizer.domain.equipment;

import java.util.Optional;

public interface EquipmentPhotoStorage {

    void store(EquipmentPhotoId id, PhotoContent content);

    Optional<byte[]> load(EquipmentPhotoId id);

    void remove(EquipmentPhotoId id);
}
