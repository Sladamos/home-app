package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RouteJpaEntityRepository extends JpaRepository<RouteJpaEntity, UUID> {

    List<RouteJpaEntity> findAllByOrderByEntryNumberAsc();

    List<RouteJpaEntity> findAllByTrashedOnIsNullOrderByEntryNumberAsc();

    List<RouteJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
