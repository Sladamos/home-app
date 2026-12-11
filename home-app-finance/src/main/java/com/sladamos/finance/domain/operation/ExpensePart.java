package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpensePurpose;

public record ExpensePart(ExpenseKindId kindId, ExpensePurpose purpose, String name, MoneyAmount amount) {

    public static final int MAX_NAME_LENGTH = 200;

    public ExpensePart {
        if (purpose == null) {
            throw new InvalidFinanceValueException("finance.validation.purpose");
        }
        name = name == null ? "" : name.strip();
        if (name.length() > MAX_NAME_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.text");
        }
    }
}
