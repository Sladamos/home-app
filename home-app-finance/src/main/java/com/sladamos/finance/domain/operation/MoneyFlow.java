package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import java.util.Optional;

public sealed interface MoneyFlow permits Expense, Income, Transfer {

    OperationType type();

    MoneyAmount amount();

    Optional<AccountId> from();

    Optional<AccountId> to();

    Optional<IncomeOrigin> origin();

    Optional<Purchase> purchase();

    boolean needsTitle();
}
