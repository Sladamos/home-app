package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PutRecurringExpenseRequest;
import com.sladamos.finance.application.recurring.PutRecurringExpenseCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import org.springframework.stereotype.Component;

@Component
public class FinanceRecurringExpenseRequestMapper {

    public PutRecurringExpenseCommand putRecurringExpenseCommand(
            RecurringExpenseId id, PutRecurringExpenseRequest request) {
        if (request.amount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        if (request.dayOfMonth() == null) {
            throw new InvalidFinanceValueException("finance.validation.dayOfMonth");
        }
        AccountId accountId = new AccountId(request.accountId());
        ExpenseKindId kindId = new ExpenseKindId(request.kindId());
        MoneyAmount amount = new MoneyAmount(request.amount());
        ExpensePart part = new ExpensePart(kindId, request.purpose(), "", amount);
        RecurringExpenseDetails details = new RecurringExpenseDetails(request.title(), accountId, part);
        MonthlyRhythm rhythm = new MonthlyRhythm(request.startDate(), request.dayOfMonth());
        return new PutRecurringExpenseCommand(id, details, rhythm, request.resumedFrom());
    }
}
