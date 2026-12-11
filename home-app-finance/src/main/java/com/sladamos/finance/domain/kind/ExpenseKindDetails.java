package com.sladamos.finance.domain.kind;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;

public record ExpenseKindDetails(FinanceName name, FinanceIcon icon, ExpensePurpose purpose) {

    public ExpenseKindDetails {
        if (purpose == null) {
            throw new InvalidFinanceValueException("finance.validation.purpose");
        }
    }
}
