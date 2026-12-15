package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record RecurringIncomeId(UUID value) {

    public RecurringIncomeId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.recurringId");
        }
    }
}
