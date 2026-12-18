package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarrantyJpaEntityRepository extends JpaRepository<WarrantyJpaEntity, UUID> {

    List<WarrantyJpaEntity> findAllByOrderByEntryNumber();

    List<WarrantyJpaEntity> findAllByTrashedOnIsNullOrderByEntryNumber();

    List<WarrantyJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
