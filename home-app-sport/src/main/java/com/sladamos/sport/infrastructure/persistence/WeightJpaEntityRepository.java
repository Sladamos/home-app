package com.sladamos.sport.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeightJpaEntityRepository extends JpaRepository<WeightJpaEntity, UUID> {

    List<WeightJpaEntity> findAllByOrderByMeasuredOnDescEntryNumberDesc();

    List<WeightJpaEntity> findAllByTrashedOnIsNullOrderByMeasuredOnDescEntryNumberDesc();

    List<WeightJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();

    List<WeightJpaEntity> findAllByTrashedOnIsNullAndMeasuredOn(LocalDate measuredOn);
}
