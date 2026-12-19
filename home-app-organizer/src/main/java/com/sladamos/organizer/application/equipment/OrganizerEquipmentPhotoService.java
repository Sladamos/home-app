package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoStorage;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerEquipmentPhotoService {

    private static final String NOT_FOUND = "organizer.equipment.photoNotFound";

    private final EquipmentRepository equipmentRepository;
    private final EquipmentPhotoStorage equipmentPhotoStorage;

    public OrganizerEquipmentPhotoService(
            EquipmentRepository equipmentRepository, EquipmentPhotoStorage equipmentPhotoStorage) {
        this.equipmentRepository = equipmentRepository;
        this.equipmentPhotoStorage = equipmentPhotoStorage;
    }

    @Transactional(readOnly = true)
    public byte[] photo(EquipmentId equipmentId, EquipmentPhotoId photoId) {
        Equipment equipment = equipmentRepository.get(equipmentId);
        if (!equipment.shows(photoId)) {
            throw new OrganizerNotFoundException(NOT_FOUND);
        }
        Optional<byte[]> content = equipmentPhotoStorage.load(photoId);
        return content.orElseThrow(() -> new OrganizerNotFoundException(NOT_FOUND));
    }

    public PutOutcome put(AddEquipmentPhotoCommand command) {
        Equipment equipment = equipmentRepository.get(command.equipmentId());
        Equipment changed = equipment.withPhoto(command.photoId());
        if (equipment.shows(command.photoId())) {
            return PutOutcome.ALREADY_EXISTED;
        }
        equipmentRepository.save(changed);
        equipmentPhotoStorage.store(command.photoId(), command.content());
        equipment.photoId().ifPresent(equipmentPhotoStorage::remove);
        return PutOutcome.CREATED;
    }

    public void remove(EquipmentId equipmentId, EquipmentPhotoId photoId) {
        Equipment equipment = equipmentRepository.get(equipmentId);
        Equipment changed = equipment.withoutPhoto();
        if (!equipment.shows(photoId)) {
            return;
        }
        equipmentRepository.save(changed);
        equipmentPhotoStorage.remove(photoId);
    }
}
