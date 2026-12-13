package com.sladamos.finance.domain.goal;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record GoalId(UUID value) {

    public GoalId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.goalId");
        }
    }
}
