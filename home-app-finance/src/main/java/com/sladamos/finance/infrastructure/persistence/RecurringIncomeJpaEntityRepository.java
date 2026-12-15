package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringIncomeJpaEntityRepository extends JpaRepository<RecurringIncomeJpaEntity, UUID> {

    List<RecurringIncomeJpaEntity> findAllByOrderByEntryNumber();

    boolean existsByAccountId(UUID accountId);

    boolean existsByStepsAccountId(UUID accountId);
}
