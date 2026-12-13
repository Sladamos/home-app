package com.sladamos.finance.domain.goal;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;

public record GoalEntry(GoalEntryId id, MoneyAmount amount, LocalDate date) {

    public GoalEntry {
        if (date == null) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
    }
}
