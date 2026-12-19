package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentEntryJpaEntityRepository extends JpaRepository<EquipmentEntryJpaEntity, UUID> {

    List<EquipmentEntryJpaEntity> findAllByOrderByDayDescEntryNumberDesc();

    List<EquipmentEntryJpaEntity> findAllByEquipmentIdOrderByDayDescEntryNumberDesc(UUID equipmentId);
}
