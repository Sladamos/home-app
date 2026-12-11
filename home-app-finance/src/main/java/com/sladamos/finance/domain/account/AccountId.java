package com.sladamos.finance.domain.account;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record AccountId(UUID value) {

    public AccountId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.accountId");
        }
    }
}
