package com.sladamos.finance.api;

import com.sladamos.finance.api.request.IncomeStepRequest;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.recurring.IncomeStep;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class FinanceIncomeStepRequestMapper {

    public List<IncomeStep> incomeSteps(List<IncomeStepRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        return requests.stream().map(this::incomeStep).toList();
    }

    private IncomeStep incomeStep(IncomeStepRequest request) {
        if (request == null) {
            throw new InvalidFinanceValueException("finance.validation.stepType");
        }
        if (request.amount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        MoneyAmount amount = new MoneyAmount(request.amount());
        AccountId accountId = request.accountId() == null ? null : new AccountId(request.accountId());
        return new IncomeStep(request.type(), amount, accountId, request.purpose());
    }
}
