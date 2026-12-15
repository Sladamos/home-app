package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.recurring.IncomeStep;
import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import com.sladamos.finance.domain.recurring.MonthlySchedule;
import com.sladamos.finance.domain.recurring.RecurringIncome;
import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
import com.sladamos.finance.domain.recurring.RecurringIncomeRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaRecurringIncomeRepository implements RecurringIncomeRepository {

    private final RecurringIncomeJpaEntityRepository recurringIncomeJpaEntityRepository;

    public JpaRecurringIncomeRepository(RecurringIncomeJpaEntityRepository recurringIncomeJpaEntityRepository) {
        this.recurringIncomeJpaEntityRepository = recurringIncomeJpaEntityRepository;
    }

    @Override
    public List<RecurringIncome> all() {
        return recurringIncomeJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(this::recurringIncomeOf)
                .toList();
    }

    @Override
    public Optional<RecurringIncome> findById(RecurringIncomeId id) {
        return recurringIncomeJpaEntityRepository.findById(id.value()).map(this::recurringIncomeOf);
    }

    @Override
    public void save(RecurringIncome recurringIncome) {
        UUID id = recurringIncome.id().value();
        RecurringIncomeJpaEntity entity =
                recurringIncomeJpaEntityRepository.findById(id).orElseGet(() -> new RecurringIncomeJpaEntity(id));
        RecurringIncomeDetails details = recurringIncome.details();
        MonthlySchedule schedule = recurringIncome.schedule();
        entity.setTitle(details.title());
        entity.setAmount(details.amount().cents());
        entity.setAccountId(details.accountId().value());
        entity.setSource(details.source());
        entity.setStartDate(schedule.rhythm().startDate());
        entity.setDayOfMonth(schedule.rhythm().dayOfMonth());
        entity.setNextDate(schedule.nextDate());
        List<IncomeStepJpaValue> steps =
                details.steps().stream().map(this::valueOf).toList();
        entity.setSteps(steps);
        recurringIncomeJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(RecurringIncomeId id) {
        recurringIncomeJpaEntityRepository.deleteById(id.value());
    }

    @Override
    public boolean usesAccount(AccountId accountId) {
        UUID id = accountId.value();
        return recurringIncomeJpaEntityRepository.existsByAccountId(id)
                || recurringIncomeJpaEntityRepository.existsByStepsAccountId(id);
    }

    private RecurringIncome recurringIncomeOf(RecurringIncomeJpaEntity entity) {
        RecurringIncomeId id = new RecurringIncomeId(entity.getId());
        AccountId accountId = new AccountId(entity.getAccountId());
        MoneyAmount amount = new MoneyAmount(entity.getAmount());
        List<IncomeStep> steps = entity.getSteps().stream().map(this::stepOf).toList();
        RecurringIncomeDetails details =
                new RecurringIncomeDetails(entity.getTitle(), accountId, amount, entity.getSource(), steps);
        MonthlyRhythm rhythm = new MonthlyRhythm(entity.getStartDate(), entity.getDayOfMonth());
        MonthlySchedule schedule = new MonthlySchedule(rhythm, entity.getNextDate());
        return new RecurringIncome(id, details, schedule);
    }

    private IncomeStepJpaValue valueOf(IncomeStep step) {
        UUID accountId = step.isTransfer() ? step.accountId().value() : null;
        return new IncomeStepJpaValue(step.type(), step.amount().cents(), accountId, step.purpose());
    }

    private IncomeStep stepOf(IncomeStepJpaValue value) {
        AccountId accountId = value.accountId() == null ? null : new AccountId(value.accountId());
        MoneyAmount amount = new MoneyAmount(value.amount());
        return new IncomeStep(value.type(), amount, accountId, value.purpose());
    }
}
