package com.sladamos.finance.domain.assignment;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpensePurpose;

public record PurposeShare(ExpensePurpose purpose, MoneyAmount amount) {

    public PurposeShare {
        if (purpose == null) {
            throw new InvalidFinanceValueException("finance.validation.purpose");
        }
        if (amount == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
    }
}
