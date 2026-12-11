package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaExpenseKindRepository implements ExpenseKindRepository {

    private final ExpenseKindJpaEntityRepository expenseKindJpaEntityRepository;
    private final ExpenseKindPersistenceMapper expenseKindPersistenceMapper;

    public JpaExpenseKindRepository(
            ExpenseKindJpaEntityRepository expenseKindJpaEntityRepository,
            ExpenseKindPersistenceMapper expenseKindPersistenceMapper) {
        this.expenseKindJpaEntityRepository = expenseKindJpaEntityRepository;
        this.expenseKindPersistenceMapper = expenseKindPersistenceMapper;
    }

    @Override
    public List<ExpenseKind> all() {
        return expenseKindJpaEntityRepository.findAllByOrderByPlace().stream()
                .map(expenseKindPersistenceMapper::toKind)
                .toList();
    }

    @Override
    public Optional<ExpenseKind> findById(ExpenseKindId id) {
        return expenseKindJpaEntityRepository.findById(id.value()).map(expenseKindPersistenceMapper::toKind);
    }

    @Override
    public ExpenseKind get(ExpenseKindId id) {
        return findById(id).orElseThrow(() -> new FinanceNotFoundException("finance.kind.notFound"));
    }

    @Override
    public void save(ExpenseKind kind) {
        UUID id = kind.id().value();
        ExpenseKindJpaEntity entity =
                expenseKindJpaEntityRepository.findById(id).orElseGet(() -> newEntity(id));
        expenseKindPersistenceMapper.copy(kind, entity);
        expenseKindJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(ExpenseKindId id) {
        expenseKindJpaEntityRepository.deleteById(id.value());
    }

    private ExpenseKindJpaEntity newEntity(UUID id) {
        int place = expenseKindJpaEntityRepository
                .findFirstByOrderByPlaceDesc()
                .map(last -> last.getPlace() + 1)
                .orElse(0);
        return new ExpenseKindJpaEntity(id, place);
    }
}
