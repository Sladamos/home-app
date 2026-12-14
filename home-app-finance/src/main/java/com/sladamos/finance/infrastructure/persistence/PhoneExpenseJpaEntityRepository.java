package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhoneExpenseJpaEntityRepository extends JpaRepository<PhoneExpenseJpaEntity, UUID> {

    List<PhoneExpenseJpaEntity> findAllByOrderByEntryNumber();
}
