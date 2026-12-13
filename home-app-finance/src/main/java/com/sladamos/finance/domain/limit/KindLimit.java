package com.sladamos.finance.domain.limit;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;

public record KindLimit(ExpenseKindId kindId, MoneyAmount amount) {

    public KindLimit {
        if (amount == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
    }
}
