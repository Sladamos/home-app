package com.sladamos.finance.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OperationJpaEntityRepository extends JpaRepository<OperationJpaEntity, UUID> {

    @EntityGraph(attributePaths = "parts")
    List<OperationJpaEntity> findAllByOrderByDateDescEntryNumberDesc();

    @EntityGraph(attributePaths = "parts")
    List<OperationJpaEntity> findAllByDebtIdOrderByDateAscEntryNumberAsc(UUID debtId);

    @EntityGraph(attributePaths = "parts")
    List<OperationJpaEntity> findAllByRefundedIdOrderByDateAscEntryNumberAsc(UUID refundedId);

    @EntityGraph(attributePaths = "parts")
    Optional<OperationJpaEntity> findWithPartsById(UUID id);

    @Query("SELECT COUNT(operation) > 0 FROM FinanceOperation operation"
            + " WHERE operation.fromAccountId = :accountId OR operation.toAccountId = :accountId")
    boolean usesAccount(UUID accountId);

    @Query("SELECT COUNT(operation) > 0 FROM FinanceOperation operation JOIN operation.parts part"
            + " WHERE part.kindId = :kindId")
    boolean usesKind(UUID kindId);
}
