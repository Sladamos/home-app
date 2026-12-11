package com.sladamos.finance.domain.account;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;

public record AccountDetails(FinanceName name, FinanceIcon icon, AccountType type) {

    public AccountDetails {
        if (type == null) {
            throw new InvalidFinanceValueException("finance.validation.accountType");
        }
    }
}
