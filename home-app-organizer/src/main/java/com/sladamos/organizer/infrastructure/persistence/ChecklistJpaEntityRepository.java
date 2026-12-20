package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChecklistJpaEntityRepository extends JpaRepository<ChecklistJpaEntity, UUID> {

    List<ChecklistJpaEntity> findAllByOrderByEntryNumberAsc();

    List<ChecklistJpaEntity> findAllByTrashedOnIsNullOrderByEntryNumberDesc();

    List<ChecklistJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
