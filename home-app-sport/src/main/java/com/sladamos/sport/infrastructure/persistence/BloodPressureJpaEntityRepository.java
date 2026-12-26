package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BloodPressureJpaEntityRepository extends JpaRepository<BloodPressureJpaEntity, UUID> {

    List<BloodPressureJpaEntity> findAllByOrderByMeasuredAtDescEntryNumberDesc();

    List<BloodPressureJpaEntity> findAllByTrashedOnIsNullOrderByMeasuredAtDescEntryNumberDesc();

    List<BloodPressureJpaEntity> findAllByTrashedOnIsNotNullOrderByTrashedOnDescEntryNumberDesc();
}
