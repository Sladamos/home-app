package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaRecurringExpenseRepository implements RecurringExpenseRepository {

    private final RecurringExpenseJpaEntityRepository recurringExpenseJpaEntityRepository;

    public JpaRecurringExpenseRepository(RecurringExpenseJpaEntityRepository recurringExpenseJpaEntityRepository) {
        this.recurringExpenseJpaEntityRepository = recurringExpenseJpaEntityRepository;
    }

    @Override
    public List<RecurringExpense> all() {
        return recurringExpenseJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(this::recurringExpenseOf)
                .toList();
    }

    @Override
    public Optional<RecurringExpense> findById(RecurringExpenseId id) {
        return recurringExpenseJpaEntityRepository.findById(id.value()).map(this::recurringExpenseOf);
    }

    @Override
    public void save(RecurringExpense recurringExpense) {
        UUID id = recurringExpense.id().value();
        RecurringExpenseJpaEntity entity =
                recurringExpenseJpaEntityRepository.findById(id).orElseGet(() -> new RecurringExpenseJpaEntity(id));
        RecurringExpenseDetails details = recurringExpense.details();
        ExpensePart part = details.part();
        MonthlySchedule schedule = recurringExpense.schedule();
        entity.setTitle(details.title());
        entity.setAmount(part.amount().cents());
        entity.setAccountId(details.accountId().value());
        entity.setKindId(part.kindId().value());
        entity.setPurpose(part.purpose());
        entity.setStartDate(schedule.rhythm().startDate());
        entity.setDayOfMonth(schedule.rhythm().dayOfMonth());
        entity.setNextDate(schedule.nextDate());
        recurringExpenseJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(RecurringExpenseId id) {
        recurringExpenseJpaEntityRepository.deleteById(id.value());
    }

    @Override
    public boolean usesAccount(AccountId accountId) {
        return recurringExpenseJpaEntityRepository.existsByAccountId(accountId.value());
    }

    @Override
    public boolean usesKind(ExpenseKindId kindId) {
        return recurringExpenseJpaEntityRepository.existsByKindId(kindId.value());
    }

    private RecurringExpense recurringExpenseOf(RecurringExpenseJpaEntity entity) {
        RecurringExpenseId id = new RecurringExpenseId(entity.getId());
        AccountId accountId = new AccountId(entity.getAccountId());
        ExpenseKindId kindId = new ExpenseKindId(entity.getKindId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        ExpensePart part = new ExpensePart(kindId, entity.getPurpose(), "", amount);
        RecurringExpenseDetails details = new RecurringExpenseDetails(entity.getTitle(), accountId, part);
        MonthlyRhythm rhythm = new MonthlyRhythm(entity.getStartDate(), entity.getDayOfMonth());
        MonthlySchedule schedule = new MonthlySchedule(rhythm, entity.getNextDate());
        return new RecurringExpense(id, details, schedule);
    }
}
