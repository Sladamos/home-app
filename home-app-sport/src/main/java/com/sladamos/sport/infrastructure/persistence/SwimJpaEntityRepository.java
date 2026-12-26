package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SwimJpaEntityRepository extends JpaRepository<SwimJpaEntity, UUID> {

    List<SwimJpaEntity> findAllByOrderBySwumOnDescEntryNumberDesc();

    List<SwimJpaEntity> findAllByTrashedOnIsNullOrderBySwumOnDescEntryNumberDesc();

    List<SwimJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
