package com.sladamos.finance.application.goal;

import com.sladamos.finance.application.PutOutcome;
import com.sladamos.finance.domain.exception.FinanceNotFoundException;
import com.sladamos.finance.domain.goal.Goal;
import com.sladamos.finance.domain.goal.GoalDetails;
import com.sladamos.finance.domain.goal.GoalEntry;
import com.sladamos.finance.domain.goal.GoalEntryId;
import com.sladamos.finance.domain.goal.GoalId;
import com.sladamos.finance.domain.goal.GoalPeriod;
import com.sladamos.finance.domain.goal.GoalRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class FinanceGoalService {

    private final GoalRepository goalRepository;

    public FinanceGoalService(GoalRepository goalRepository) {
        this.goalRepository = goalRepository;
    }

    @Transactional(readOnly = true)
    public List<GoalView> all() {
        return goalRepository.all().stream().map(this::viewOf).toList();
    }

    public PutOutcome put(PutGoalCommand command) {
        Optional<Goal> existing = goalRepository.findById(command.id());
        Goal goal = existing.map(known -> known.withDetails(command.details()))
                .orElseGet(() -> new Goal(command.id(), command.details(), List.of()));
        goalRepository.save(goal);
        return existing.isPresent() ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public PutOutcome putEntry(PutGoalEntryCommand command) {
        Goal goal = goalRepository
                .findById(command.goalId())
                .orElseThrow(() -> new FinanceNotFoundException("finance.goal.notFound"));
        GoalEntry entry = command.entry();
        Goal changed = goal.withEntry(entry);
        goalRepository.save(changed);
        return goal.hasEntry(entry.id()) ? PutOutcome.ALREADY_EXISTED : PutOutcome.CREATED;
    }

    public void removeEntry(GoalId goalId, GoalEntryId entryId) {
        Optional<Goal> goal = goalRepository.findById(goalId);
        goal.map(known -> known.withoutEntry(entryId)).ifPresent(goalRepository::save);
    }

    public void remove(GoalId id) {
        goalRepository.remove(id);
    }

    private GoalView viewOf(Goal goal) {
        GoalDetails details = goal.details();
        GoalPeriod period = details.period();
        List<GoalEntryView> entries =
                goal.entries().stream().map(this::entryViewOf).toList();
        return new GoalView(
                goal.id().value(),
                details.name().value(),
                details.target().cents(),
                period.start(),
                period.deadline(),
                entries);
    }

    private GoalEntryView entryViewOf(GoalEntry entry) {
        return new GoalEntryView(entry.id().value(), entry.amount().cents(), entry.date());
    }
}
