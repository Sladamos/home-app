package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringExpenseJpaEntityRepository extends JpaRepository<RecurringExpenseJpaEntity, UUID> {

    List<RecurringExpenseJpaEntity> findAllByOrderByEntryNumber();

    boolean existsByAccountId(UUID accountId);

    boolean existsByKindId(UUID kindId);
}
