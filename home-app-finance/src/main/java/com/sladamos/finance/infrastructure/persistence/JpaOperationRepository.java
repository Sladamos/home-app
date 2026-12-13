package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.Operation;
import com.sladamos.finance.domain.operation.OperationId;
import com.sladamos.finance.domain.operation.OperationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaOperationRepository implements OperationRepository {

    private final OperationJpaEntityRepository operationJpaEntityRepository;
    private final OperationPersistenceMapper operationPersistenceMapper;

    public JpaOperationRepository(
            OperationJpaEntityRepository operationJpaEntityRepository,
            OperationPersistenceMapper operationPersistenceMapper) {
        this.operationJpaEntityRepository = operationJpaEntityRepository;
        this.operationPersistenceMapper = operationPersistenceMapper;
    }

    @Override
    public List<Operation> newestFirst() {
        return operationJpaEntityRepository.findAllByOrderByDateDescEntryNumberDesc().stream()
                .map(operationPersistenceMapper::toOperation)
                .toList();
    }

    @Override
    public Optional<Operation> findById(OperationId id) {
        return operationJpaEntityRepository.findWithPartsById(id.value()).map(operationPersistenceMapper::toOperation);
    }

    @Override
    public Operation get(OperationId id) {
        return findById(id).orElseThrow(() -> new FinanceNotFoundException("finance.operation.notFound"));
    }

    @Override
    public List<Operation> settlementsOf(OperationId debtId) {
        return operationJpaEntityRepository.findAllByDebtIdOrderByDateAscEntryNumberAsc(debtId.value()).stream()
                .map(operationPersistenceMapper::toOperation)
                .toList();
    }

    @Override
    public List<Operation> refundsOf(OperationId expenseId) {
        return operationJpaEntityRepository.findAllByRefundedIdOrderByDateAscEntryNumberAsc(expenseId.value()).stream()
                .map(operationPersistenceMapper::toOperation)
                .toList();
    }

    @Override
    public void save(Operation operation) {
        UUID id = operation.id().value();
        OperationJpaEntity entity =
                operationJpaEntityRepository.findWithPartsById(id).orElseGet(() -> new OperationJpaEntity(id));
        operationPersistenceMapper.copy(operation, entity);
        operationJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(OperationId id) {
        operationJpaEntityRepository.deleteById(id.value());
    }

    @Override
    public boolean usesAccount(AccountId id) {
        return operationJpaEntityRepository.usesAccount(id.value());
    }

    @Override
    public boolean usesKind(ExpenseKindId id) {
        return operationJpaEntityRepository.usesKind(id.value());
    }
}
