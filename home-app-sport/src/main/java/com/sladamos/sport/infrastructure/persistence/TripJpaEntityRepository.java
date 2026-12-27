package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripJpaEntityRepository extends JpaRepository<TripJpaEntity, UUID> {

    List<TripJpaEntity> findAllByOrderByDoneOnDescEntryNumberDesc();

    List<TripJpaEntity> findAllByTrashedOnIsNullOrderByDoneOnDescEntryNumberDesc();

    List<TripJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
