package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentJpaEntityRepository extends JpaRepository<EquipmentJpaEntity, UUID> {

    List<EquipmentJpaEntity> findAllByOrderByEntryNumber();

    List<EquipmentJpaEntity> findAllByTrashedOnIsNullOrderByEntryNumber();

    List<EquipmentJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
