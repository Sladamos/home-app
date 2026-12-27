package com.sladamos.sport.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciseJpaEntityRepository extends JpaRepository<ExerciseJpaEntity, UUID> {

    List<ExerciseJpaEntity> findAllByOrderByEntryNumber();
}
