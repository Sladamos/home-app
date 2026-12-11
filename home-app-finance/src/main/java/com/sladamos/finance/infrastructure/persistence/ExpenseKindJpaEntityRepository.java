package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpenseKindJpaEntityRepository extends JpaRepository<ExpenseKindJpaEntity, UUID> {

    List<ExpenseKindJpaEntity> findAllByOrderByPlace();

    Optional<ExpenseKindJpaEntity> findFirstByOrderByPlaceDesc();
}
