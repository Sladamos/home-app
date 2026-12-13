package com.sladamos.finance.domain.contents;

import com.sladamos.finance.domain.goal.Goal;
import com.sladamos.finance.domain.recurring.RecurringExpense;
import java.util.List;

public record FinancePlans(List<RecurringExpense> recurringExpenses, List<Goal> goals) {

    public FinancePlans {
        recurringExpenses = List.copyOf(recurringExpenses);
        goals = List.copyOf(goals);
    }
}
