package com.sladamos.finance.api;

import com.sladamos.finance.api.request.BookRecurringMonthRequest;
import com.sladamos.finance.api.request.PutRecurringIncomeRequest;
import com.sladamos.finance.application.recurring.BookRecurringIncomeMonthCommand;
import com.sladamos.finance.application.recurring.PlannedRhythm;
import com.sladamos.finance.application.recurring.PutRecurringIncomeCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
import org.springframework.stereotype.Component;

@Component
public class FinanceRecurringIncomeRequestMapper {

    private final FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper;

    public FinanceRecurringIncomeRequestMapper(FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper) {
        this.financeRecurringMonthRequestMapper = financeRecurringMonthRequestMapper;
    }

    public PutRecurringIncomeCommand putRecurringIncomeCommand(
            RecurringIncomeId id, PutRecurringIncomeRequest request) {
        if (request.amount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        PlannedRhythm plannedRhythm = financeRecurringMonthRequestMapper.plannedRhythm(request);
        AccountId accountId = new AccountId(request.accountId());
        MoneyAmount amount = new MoneyAmount(request.amount());
        RecurringIncomeDetails details =
                new RecurringIncomeDetails(request.title(), accountId, amount, request.source());
        return new PutRecurringIncomeCommand(id, details, plannedRhythm);
    }

    public BookRecurringIncomeMonthCommand bookRecurringIncomeMonthCommand(
            RecurringIncomeId id, String month, BookRecurringMonthRequest request) {
        BookedMonth bookedMonth = financeRecurringMonthRequestMapper.bookedMonth(month, request);
        return new BookRecurringIncomeMonthCommand(id, bookedMonth);
    }
}
