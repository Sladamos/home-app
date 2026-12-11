package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.kind.ExpenseKind;
import com.sladamos.finance.domain.kind.ExpenseKindDetails;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpenseKindRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaExpenseKindRepository implements ExpenseKindRepository {

    private final ExpenseKindJpaEntityRepository expenseKindJpaEntityRepository;

    public JpaExpenseKindRepository(ExpenseKindJpaEntityRepository expenseKindJpaEntityRepository) {
        this.expenseKindJpaEntityRepository = expenseKindJpaEntityRepository;
    }

    @Override
    public List<ExpenseKind> all() {
        return expenseKindJpaEntityRepository.findAllByOrderByPlace().stream()
                .map(this::toKind)
                .toList();
    }

    @Override
    public Optional<ExpenseKind> findById(ExpenseKindId id) {
        return expenseKindJpaEntityRepository.findById(id.value()).map(this::toKind);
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
        ExpenseKindDetails details = kind.details();
        entity.setName(details.name().value());
        entity.setNameKey(details.name().key());
        entity.setIcon(details.icon().value());
        entity.setPurpose(details.purpose());
        entity.setArchived(kind.archived());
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

    private ExpenseKind toKind(ExpenseKindJpaEntity entity) {
        ExpenseKindId id = new ExpenseKindId(entity.getId());
        FinanceName name = new FinanceName(entity.getName());
        FinanceIcon icon = new FinanceIcon(entity.getIcon());
        ExpenseKindDetails details = new ExpenseKindDetails(name, icon, entity.getPurpose());
        return new ExpenseKind(id, details, entity.isArchived());
    }
}
