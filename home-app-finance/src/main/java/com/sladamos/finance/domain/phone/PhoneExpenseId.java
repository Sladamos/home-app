package com.sladamos.finance.domain.phone;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record PhoneExpenseId(UUID value) {

    public PhoneExpenseId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.phoneExpenseId");
        }
    }
}
