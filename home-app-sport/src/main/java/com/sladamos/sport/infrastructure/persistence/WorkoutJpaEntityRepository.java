package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutJpaEntityRepository extends JpaRepository<WorkoutJpaEntity, UUID> {

    List<WorkoutJpaEntity> findAllByOrderByTrainedOnDescEntryNumberDesc();

    List<WorkoutJpaEntity> findAllByTrashedOnIsNullOrderByTrainedOnDescEntryNumberDesc();

    List<WorkoutJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
