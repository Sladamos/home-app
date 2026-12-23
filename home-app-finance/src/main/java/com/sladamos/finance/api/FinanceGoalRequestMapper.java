package com.sladamos.finance.api;

import com.sladamos.finance.api.request.GoalEntryPath;
import com.sladamos.finance.api.request.PutGoalEntryRequest;
import com.sladamos.finance.api.request.PutGoalRequest;
import com.sladamos.finance.application.goal.PutGoalCommand;
import com.sladamos.finance.application.goal.PutGoalEntryCommand;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.goal.GoalDetails;
import com.sladamos.finance.domain.goal.GoalEntry;
import com.sladamos.finance.domain.goal.GoalEntryId;
import com.sladamos.finance.domain.goal.GoalId;
import com.sladamos.finance.domain.goal.GoalPeriod;
import org.springframework.stereotype.Component;

@Component
public class FinanceGoalRequestMapper {

    public PutGoalCommand putGoalCommand(GoalId id, PutGoalRequest request) {
        FinanceName name = new FinanceName(request.name());
        MoneyAmount target = amountOf(request.target());
        GoalPeriod period = new GoalPeriod(request.startDate(), request.deadline());
        GoalDetails details = new GoalDetails(name, target, period);
        return new PutGoalCommand(id, details);
    }

    public PutGoalEntryCommand putGoalEntryCommand(GoalEntryPath path, PutGoalEntryRequest request) {
        MoneyAmount amount = amountOf(request.amount());
        GoalEntry entry = new GoalEntry(new GoalEntryId(path.entryId()), amount, request.date());
        return new PutGoalEntryCommand(new GoalId(path.goalId()), entry);
    }

    private MoneyAmount amountOf(Long cents) {
        if (cents == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        return new MoneyAmount(cents);
    }
}
