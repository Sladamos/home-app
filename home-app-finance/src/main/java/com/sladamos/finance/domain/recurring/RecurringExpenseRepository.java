package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import java.util.List;
import java.util.Optional;

public interface RecurringExpenseRepository {

    List<RecurringExpense> all();

    Optional<RecurringExpense> findById(RecurringExpenseId id);

    void save(RecurringExpense recurringExpense);

    void remove(RecurringExpenseId id);

    boolean usesAccount(AccountId accountId);

    boolean usesKind(ExpenseKindId kindId);
}
