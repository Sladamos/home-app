package com.sladamos.finance.domain.goal;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record GoalEntryId(UUID value) {

    public GoalEntryId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.goalEntryId");
        }
    }
}
