package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;
import java.time.YearMonth;

public record BookedMonth(YearMonth month, LocalDate date, MoneyAmount amount) {

    public BookedMonth {
        if (month == null) {
            throw new InvalidFinanceValueException("finance.validation.month");
        }
        if (date == null) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
        if (amount == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
    }
}
