package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.contents.FinancePlans;
import com.sladamos.finance.domain.contents.FinanceSettings;
import com.sladamos.finance.domain.goal.Goal;
import com.sladamos.finance.domain.goal.GoalRepository;
import com.sladamos.finance.domain.kind.HighlightedKinds;
import com.sladamos.finance.domain.kind.HighlightedKindsRepository;
import com.sladamos.finance.domain.limit.MonthlyLimits;
import com.sladamos.finance.domain.limit.MonthlyLimitsRepository;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import com.sladamos.finance.domain.recurring.RecurringExpenseRepository;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class FinanceSettingsStore {

    private final HighlightedKindsRepository highlightedKindsRepository;
    private final MonthlyLimitsRepository monthlyLimitsRepository;
    private final RecurringExpenseRepository recurringExpenseRepository;
    private final GoalRepository goalRepository;

    public FinanceSettingsStore(
            HighlightedKindsRepository highlightedKindsRepository,
            MonthlyLimitsRepository monthlyLimitsRepository,
            RecurringExpenseRepository recurringExpenseRepository,
            GoalRepository goalRepository) {
        this.highlightedKindsRepository = highlightedKindsRepository;
        this.monthlyLimitsRepository = monthlyLimitsRepository;
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.goalRepository = goalRepository;
    }

    public FinanceSettings current() {
        HighlightedKinds highlightedKinds = highlightedKindsRepository.current();
        MonthlyLimits monthlyLimits = monthlyLimitsRepository.current();
        List<RecurringExpense> recurringExpenses = recurringExpenseRepository.all();
        List<Goal> goals = goalRepository.all();
        FinancePlans plans = new FinancePlans(recurringExpenses, goals);
        return new FinanceSettings(highlightedKinds, monthlyLimits, plans);
    }

    public void save(FinanceSettings settings) {
        highlightedKindsRepository.save(settings.highlightedKinds());
        monthlyLimitsRepository.save(settings.monthlyLimits());
        FinancePlans plans = settings.plans();
        plans.recurringExpenses().forEach(recurringExpenseRepository::save);
        plans.goals().forEach(goalRepository::save);
    }
}
