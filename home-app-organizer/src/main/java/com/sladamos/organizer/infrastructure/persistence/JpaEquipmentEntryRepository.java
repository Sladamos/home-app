package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.equipment.EquipmentEntry;
import com.sladamos.organizer.domain.equipment.EquipmentEntryId;
import com.sladamos.organizer.domain.equipment.EquipmentEntryRepository;
import com.sladamos.organizer.domain.equipment.EquipmentId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaEquipmentEntryRepository implements EquipmentEntryRepository {

    private final EquipmentEntryJpaEntityRepository equipmentEntryJpaEntityRepository;
    private final EquipmentPersistenceMapper equipmentPersistenceMapper;

    public JpaEquipmentEntryRepository(
            EquipmentEntryJpaEntityRepository equipmentEntryJpaEntityRepository,
            EquipmentPersistenceMapper equipmentPersistenceMapper) {
        this.equipmentEntryJpaEntityRepository = equipmentEntryJpaEntityRepository;
        this.equipmentPersistenceMapper = equipmentPersistenceMapper;
    }

    @Override
    public List<EquipmentEntry> allFromNewest() {
        return equipmentEntryJpaEntityRepository.findAllByOrderByDayDescEntryNumberDesc().stream()
                .map(equipmentPersistenceMapper::toEntry)
                .toList();
    }

    @Override
    public List<EquipmentEntry> ofEquipmentFromNewest(EquipmentId equipmentId) {
        return equipmentEntryJpaEntityRepository
                .findAllByEquipmentIdOrderByDayDescEntryNumberDesc(equipmentId.value())
                .stream()
                .map(equipmentPersistenceMapper::toEntry)
                .toList();
    }

    @Override
    public Optional<EquipmentEntry> findById(EquipmentEntryId id) {
        return equipmentEntryJpaEntityRepository.findById(id.value()).map(equipmentPersistenceMapper::toEntry);
    }

    @Override
    public void save(EquipmentEntry entry) {
        UUID id = entry.id().value();
        EquipmentEntryJpaEntity entity =
                equipmentEntryJpaEntityRepository.findById(id).orElseGet(() -> new EquipmentEntryJpaEntity(id));
        equipmentPersistenceMapper.copy(entry, entity);
        equipmentEntryJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(EquipmentEntryId id) {
        equipmentEntryJpaEntityRepository.deleteById(id.value());
        equipmentEntryJpaEntityRepository.flush();
    }
}
