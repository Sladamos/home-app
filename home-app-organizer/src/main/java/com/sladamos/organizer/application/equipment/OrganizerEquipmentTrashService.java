package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoStorage;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.equipment.ManualStorage;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerEquipmentTrashService {

    private final EquipmentRepository equipmentRepository;
    private final EquipmentPhotoStorage equipmentPhotoStorage;
    private final ManualStorage manualStorage;
    private final EquipmentViewMapper equipmentViewMapper;
    private final Clock clock;

    public OrganizerEquipmentTrashService(
            EquipmentRepository equipmentRepository,
            EquipmentPhotoStorage equipmentPhotoStorage,
            ManualStorage manualStorage,
            EquipmentViewMapper equipmentViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.equipmentRepository = equipmentRepository;
        this.equipmentPhotoStorage = equipmentPhotoStorage;
        this.manualStorage = manualStorage;
        this.equipmentViewMapper = equipmentViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedEquipmentView> all() {
        return equipmentRepository.trashed().stream()
                .map(equipmentViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(EquipmentId id) {
        Equipment equipment = equipmentRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Equipment trashed = equipment.trashed(today);
        equipmentRepository.save(trashed);
    }

    public void restore(EquipmentId id) {
        Equipment equipment = equipmentRepository.get(id);
        Equipment restored = equipment.restored();
        equipmentRepository.save(restored);
    }

    public void empty() {
        List<Equipment> trashed = equipmentRepository.trashed();
        trashed.forEach(this::removeForGood);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Equipment> trashed = equipmentRepository.trashed();
        trashed.stream().filter(equipment -> equipment.isDueForPurge(today)).forEach(this::removeForGood);
    }

    private void removeForGood(Equipment equipment) {
        equipment.photoId().ifPresent(equipmentPhotoStorage::remove);
        manualStorage.remove(equipment.id());
        equipmentRepository.remove(equipment.id());
    }
}
