package com.sladamos.finance.api;

import com.sladamos.finance.api.request.BookRecurringMonthRequest;
import com.sladamos.finance.api.request.PutRecurringExpenseRequest;
import com.sladamos.finance.api.request.RecurringMonthPath;
import com.sladamos.finance.application.recurring.BookRecurringExpenseMonthCommand;
import com.sladamos.finance.application.recurring.PlannedRhythm;
import com.sladamos.finance.application.recurring.PutRecurringExpenseCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import org.springframework.stereotype.Component;

@Component
public class FinanceRecurringExpenseRequestMapper {

    private final FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper;

    public FinanceRecurringExpenseRequestMapper(FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper) {
        this.financeRecurringMonthRequestMapper = financeRecurringMonthRequestMapper;
    }

    public PutRecurringExpenseCommand putRecurringExpenseCommand(
            RecurringExpenseId id, PutRecurringExpenseRequest request) {
        if (request.amount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        PlannedRhythm plannedRhythm = financeRecurringMonthRequestMapper.plannedRhythm(request);
        AccountId accountId = new AccountId(request.accountId());
        ExpenseKindId kindId = new ExpenseKindId(request.kindId());
        MoneyAmount amount = new MoneyAmount(request.amount());
        ExpensePart part = new ExpensePart(kindId, request.purpose(), "", amount);
        RecurringExpenseDetails details = new RecurringExpenseDetails(request.title(), accountId, part);
        return new PutRecurringExpenseCommand(id, details, plannedRhythm);
    }

    public BookRecurringExpenseMonthCommand bookRecurringExpenseMonthCommand(
            RecurringMonthPath path, BookRecurringMonthRequest request) {
        BookedMonth bookedMonth = financeRecurringMonthRequestMapper.bookedMonth(path.month(), request);
        return new BookRecurringExpenseMonthCommand(new RecurringExpenseId(path.id()), bookedMonth);
    }
}
