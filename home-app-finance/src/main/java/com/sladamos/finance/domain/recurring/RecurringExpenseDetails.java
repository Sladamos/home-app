package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.OperationNote;

public record RecurringExpenseDetails(String title, AccountId accountId, ExpensePart part) {

    public RecurringExpenseDetails {
        title = title == null ? "" : title.strip();
        if (title.isEmpty() || title.length() > OperationNote.MAX_TITLE_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.title");
        }
    }
}
