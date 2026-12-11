package com.sladamos.finance.domain.kind;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record ExpenseKindId(UUID value) {

    public ExpenseKindId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.kindId");
        }
    }
}
