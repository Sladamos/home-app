package com.sladamos.finance.domain;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.Locale;

public record FinanceName(String value) {

    public static final int MAX_LENGTH = 60;

    public FinanceName {
        if (value == null || value.isBlank()) {
            throw new InvalidFinanceValueException("finance.validation.name");
        }
        value = value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.name");
        }
    }

    public String key() {
        return value.toLowerCase(Locale.ROOT);
    }
}
