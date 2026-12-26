package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import java.util.Optional;

public sealed interface MoneyFlow
        permits BoughtForMe, Borrowed, DebtExpense, Expense, Income, Lent, PaidBack, Refund, Returned, Transfer {

    OperationType type();

    MoneyAmount amount();

    Optional<AccountId> from();

    Optional<AccountId> to();

    Optional<IncomeOrigin> origin();

    Optional<Purchase> purchase();

    Optional<DebtTerms> terms();

    Optional<OperationId> settledDebt();

    Optional<OperationId> refundedExpense();

    boolean needsTitle();
}
