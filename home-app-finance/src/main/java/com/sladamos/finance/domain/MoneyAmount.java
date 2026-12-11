package com.sladamos.finance.domain;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;

public record MoneyAmount(long cents) {

    public static final long MAX_CENTS = 99_999_999_999L;

    public MoneyAmount {
        if (cents <= 0 || cents > MAX_CENTS) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
    }
}
