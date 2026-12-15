package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.operation.IncomeSource;
import com.sladamos.finance.domain.operation.OperationNote;

public record RecurringIncomeDetails(String title, AccountId accountId, MoneyAmount amount, IncomeSource source) {

    public RecurringIncomeDetails {
        title = title == null ? "" : title.strip();
        if (title.isEmpty() || title.length() > OperationNote.MAX_TITLE_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.title");
        }
        source = source == null ? IncomeSource.OTHER : source;
    }
}
