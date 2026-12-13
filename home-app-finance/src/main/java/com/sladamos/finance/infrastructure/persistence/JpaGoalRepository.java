package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.goal.Goal;
import com.sladamos.finance.domain.goal.GoalDetails;
import com.sladamos.finance.domain.goal.GoalEntry;
import com.sladamos.finance.domain.goal.GoalEntryId;
import com.sladamos.finance.domain.goal.GoalId;
import com.sladamos.finance.domain.goal.GoalPeriod;
import com.sladamos.finance.domain.goal.GoalRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaGoalRepository implements GoalRepository {

    private final GoalJpaEntityRepository goalJpaEntityRepository;

    public JpaGoalRepository(GoalJpaEntityRepository goalJpaEntityRepository) {
        this.goalJpaEntityRepository = goalJpaEntityRepository;
    }

    @Override
    public List<Goal> all() {
        return goalJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(this::goalOf)
                .toList();
    }

    @Override
    public Optional<Goal> findById(GoalId id) {
        return goalJpaEntityRepository.findById(id.value()).map(this::goalOf);
    }

    @Override
    public void save(Goal goal) {
        UUID id = goal.id().value();
        GoalJpaEntity entity = goalJpaEntityRepository.findById(id).orElseGet(() -> new GoalJpaEntity(id));
        GoalDetails details = goal.details();
        List<GoalEntryJpaValue> entries =
                goal.entries().stream().map(this::valueOf).toList();
        entity.setName(details.name().value());
        entity.setTarget(details.target().cents());
        entity.setStartDate(details.period().start());
        entity.setDeadline(details.period().deadline());
        entity.changeEntries(entries);
        goalJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(GoalId id) {
        goalJpaEntityRepository.deleteById(id.value());
    }

    private GoalEntryJpaValue valueOf(GoalEntry entry) {
        return new GoalEntryJpaValue(entry.id().value(), entry.amount().cents(), entry.date());
    }

    private Goal goalOf(GoalJpaEntity entity) {
        GoalId id = new GoalId(entity.getId());
        FinanceName name = new FinanceName(entity.getName());
        MoneyAmount target = new MoneyAmount(entity.getTarget());
        GoalPeriod period = new GoalPeriod(entity.getStartDate(), entity.getDeadline());
        GoalDetails details = new GoalDetails(name, target, period);
        List<GoalEntry> entries =
                entity.getEntries().stream().map(this::entryOf).toList();
        return new Goal(id, details, entries);
    }

    private GoalEntry entryOf(GoalEntryJpaValue value) {
        GoalEntryId id = new GoalEntryId(value.entryId());
        MoneyAmount amount = new MoneyAmount(value.amount());
        return new GoalEntry(id, amount, value.date());
    }
}
