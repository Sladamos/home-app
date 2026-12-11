package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import java.util.Optional;

public record DepositReturn(MoneyAmount returned, long interestCents) {

    public DepositReturn {
        if (interestCents < 0 || interestCents >= returned.cents()) {
            throw new FinanceRuleViolationException("finance.deposit.interest");
        }
    }

    public MoneyAmount paidIn() {
        return new MoneyAmount(returned.cents() - interestCents);
    }

    public Optional<MoneyAmount> interest() {
        return interestCents == 0 ? Optional.empty() : Optional.of(new MoneyAmount(interestCents));
    }
}
