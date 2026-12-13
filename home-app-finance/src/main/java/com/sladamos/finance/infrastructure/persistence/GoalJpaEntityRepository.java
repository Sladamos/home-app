package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoalJpaEntityRepository extends JpaRepository<GoalJpaEntity, UUID> {

    List<GoalJpaEntity> findAllByOrderByEntryNumber();
}
