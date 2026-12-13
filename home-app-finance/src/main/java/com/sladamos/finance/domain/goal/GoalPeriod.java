package com.sladamos.finance.domain.goal;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;

public record GoalPeriod(LocalDate start, LocalDate deadline) {

    public GoalPeriod {
        if (start == null) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
        if (deadline != null && !deadline.isAfter(start)) {
            throw new InvalidFinanceValueException("finance.validation.deadline");
        }
    }
}
