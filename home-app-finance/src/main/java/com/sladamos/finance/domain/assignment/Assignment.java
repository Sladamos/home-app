package com.sladamos.finance.domain.assignment;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.time.LocalDate;

public record Assignment(AssignmentId id, AccountId accountId, PurposeShare share, LocalDate date) {

    public Assignment {
        if (date == null) {
            throw new InvalidFinanceValueException("finance.validation.date");
        }
    }
}
