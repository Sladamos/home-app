package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentJpaEntityRepository extends JpaRepository<AssignmentJpaEntity, UUID> {

    List<AssignmentJpaEntity> findAllByOrderByDateDescEntryNumberDesc();

    boolean existsByAccountId(UUID accountId);
}
