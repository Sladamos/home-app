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
import com.sladamos.finance.domain.recurring.RecurringIncome;
import com.sladamos.finance.domain.recurring.RecurringIncomeRepository;
import com.sladamos.finance.domain.template.ExpenseTemplate;
import com.sladamos.finance.domain.template.ExpenseTemplateRepository;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class FinanceSettingsStore {

    private final HighlightedKindsRepository highlightedKindsRepository;
    private final MonthlyLimitsRepository monthlyLimitsRepository;
    private final RecurringExpenseRepository recurringExpenseRepository;
    private final RecurringIncomeRepository recurringIncomeRepository;
    private final GoalRepository goalRepository;
    private final ExpenseTemplateRepository expenseTemplateRepository;

    public FinanceSettingsStore(
            HighlightedKindsRepository highlightedKindsRepository,
            MonthlyLimitsRepository monthlyLimitsRepository,
            RecurringExpenseRepository recurringExpenseRepository,
            RecurringIncomeRepository recurringIncomeRepository,
            GoalRepository goalRepository,
            ExpenseTemplateRepository expenseTemplateRepository) {
        this.highlightedKindsRepository = highlightedKindsRepository;
        this.monthlyLimitsRepository = monthlyLimitsRepository;
        this.recurringExpenseRepository = recurringExpenseRepository;
        this.recurringIncomeRepository = recurringIncomeRepository;
        this.goalRepository = goalRepository;
        this.expenseTemplateRepository = expenseTemplateRepository;
    }

    public FinanceSettings current() {
        HighlightedKinds highlightedKinds = highlightedKindsRepository.current();
        MonthlyLimits monthlyLimits = monthlyLimitsRepository.current();
        List<RecurringExpense> recurringExpenses = recurringExpenseRepository.all();
        List<RecurringIncome> recurringIncomes = recurringIncomeRepository.all();
        List<Goal> goals = goalRepository.all();
        List<ExpenseTemplate> expenseTemplates = expenseTemplateRepository.all();
        FinancePlans plans = new FinancePlans(recurringExpenses, recurringIncomes, goals, expenseTemplates);
        return new FinanceSettings(highlightedKinds, monthlyLimits, plans);
    }

    public void save(FinanceSettings settings) {
        highlightedKindsRepository.save(settings.highlightedKinds());
        monthlyLimitsRepository.save(settings.monthlyLimits());
        FinancePlans plans = settings.plans();
        plans.recurringExpenses().forEach(recurringExpenseRepository::save);
        plans.recurringIncomes().forEach(recurringIncomeRepository::save);
        plans.goals().forEach(goalRepository::save);
        plans.expenseTemplates().forEach(expenseTemplateRepository::save);
    }
}
