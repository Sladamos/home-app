package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentRepository;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaEquipmentRepository implements EquipmentRepository {

    private final EquipmentJpaEntityRepository equipmentJpaEntityRepository;
    private final EquipmentPersistenceMapper equipmentPersistenceMapper;

    public JpaEquipmentRepository(
            EquipmentJpaEntityRepository equipmentJpaEntityRepository,
            EquipmentPersistenceMapper equipmentPersistenceMapper) {
        this.equipmentJpaEntityRepository = equipmentJpaEntityRepository;
        this.equipmentPersistenceMapper = equipmentPersistenceMapper;
    }

    @Override
    public List<Equipment> all() {
        return equipmentJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(equipmentPersistenceMapper::toEquipment)
                .toList();
    }

    @Override
    public List<Equipment> active() {
        return equipmentJpaEntityRepository.findAllByTrashedOnIsNullOrderByEntryNumber().stream()
                .map(equipmentPersistenceMapper::toEquipment)
                .toList();
    }

    @Override
    public List<Equipment> trashed() {
        return equipmentJpaEntityRepository.findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc().stream()
                .map(equipmentPersistenceMapper::toEquipment)
                .toList();
    }

    @Override
    public Optional<Equipment> findById(EquipmentId id) {
        return equipmentJpaEntityRepository.findById(id.value()).map(equipmentPersistenceMapper::toEquipment);
    }

    @Override
    public Equipment get(EquipmentId id) {
        return findById(id).orElseThrow(() -> new OrganizerNotFoundException("organizer.equipment.notFound"));
    }

    @Override
    public void save(Equipment equipment) {
        UUID id = equipment.id().value();
        EquipmentJpaEntity entity =
                equipmentJpaEntityRepository.findById(id).orElseGet(() -> new EquipmentJpaEntity(id));
        equipmentPersistenceMapper.copy(equipment, entity);
        equipmentJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(EquipmentId id) {
        equipmentJpaEntityRepository.deleteById(id.value());
        equipmentJpaEntityRepository.flush();
    }
}
