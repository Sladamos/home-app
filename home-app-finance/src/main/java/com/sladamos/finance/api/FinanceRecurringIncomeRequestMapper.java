package com.sladamos.finance.api;

import com.sladamos.finance.api.request.BookRecurringIncomeMonthRequest;
import com.sladamos.finance.api.request.BookRecurringMonthRequest;
import com.sladamos.finance.api.request.PutRecurringIncomeRequest;
import com.sladamos.finance.api.request.RecurringMonthPath;
import com.sladamos.finance.application.recurring.BookRecurringIncomeMonthCommand;
import com.sladamos.finance.application.recurring.PlannedRhythm;
import com.sladamos.finance.application.recurring.PutRecurringIncomeCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.IncomeStep;
import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class FinanceRecurringIncomeRequestMapper {

    private final FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper;
    private final FinanceIncomeStepRequestMapper financeIncomeStepRequestMapper;

    public FinanceRecurringIncomeRequestMapper(
            FinanceRecurringMonthRequestMapper financeRecurringMonthRequestMapper,
            FinanceIncomeStepRequestMapper financeIncomeStepRequestMapper) {
        this.financeRecurringMonthRequestMapper = financeRecurringMonthRequestMapper;
        this.financeIncomeStepRequestMapper = financeIncomeStepRequestMapper;
    }

    public PutRecurringIncomeCommand putRecurringIncomeCommand(
            RecurringIncomeId id, PutRecurringIncomeRequest request) {
        if (request.amount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        PlannedRhythm plannedRhythm = financeRecurringMonthRequestMapper.plannedRhythm(request);
        AccountId accountId = new AccountId(request.accountId());
        MoneyAmount amount = new MoneyAmount(request.amount());
        List<IncomeStep> steps = financeIncomeStepRequestMapper.incomeSteps(request.steps());
        RecurringIncomeDetails details =
                new RecurringIncomeDetails(request.title(), accountId, amount, request.source(), steps);
        return new PutRecurringIncomeCommand(id, details, plannedRhythm);
    }

    public BookRecurringIncomeMonthCommand bookRecurringIncomeMonthCommand(
            RecurringMonthPath path, BookRecurringIncomeMonthRequest request) {
        BookRecurringMonthRequest monthRequest = new BookRecurringMonthRequest(request.date(), request.amount());
        BookedMonth bookedMonth = financeRecurringMonthRequestMapper.bookedMonth(path.month(), monthRequest);
        Optional<List<IncomeStep>> monthSteps =
                Optional.ofNullable(request.steps()).map(financeIncomeStepRequestMapper::incomeSteps);
        return new BookRecurringIncomeMonthCommand(new RecurringIncomeId(path.id()), bookedMonth, monthSteps);
    }
}
