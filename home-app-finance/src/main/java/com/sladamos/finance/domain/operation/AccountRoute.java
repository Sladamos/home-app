package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.FinanceRuleViolationException;

public record AccountRoute(AccountId from, AccountId to) {

    public AccountRoute {
        if (from.equals(to)) {
            throw new FinanceRuleViolationException("finance.operation.sameAccount");
        }
    }
}
