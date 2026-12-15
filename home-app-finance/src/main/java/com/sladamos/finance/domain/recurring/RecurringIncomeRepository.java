package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.account.AccountId;
import java.util.List;
import java.util.Optional;

public interface RecurringIncomeRepository {

    List<RecurringIncome> all();

    Optional<RecurringIncome> findById(RecurringIncomeId id);

    void save(RecurringIncome recurringIncome);

    void remove(RecurringIncomeId id);

    boolean usesAccount(AccountId accountId);
}
