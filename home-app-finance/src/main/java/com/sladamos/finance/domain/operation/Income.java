package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import java.util.Optional;

public record Income(AccountId account, MoneyAmount amount, IncomeOrigin incomeOrigin) implements MoneyFlow {

    @Override
    public OperationType type() {
        return OperationType.INCOME;
    }

    @Override
    public Optional<AccountId> from() {
        return Optional.empty();
    }

    @Override
    public Optional<AccountId> to() {
        return Optional.of(account);
    }

    @Override
    public Optional<IncomeOrigin> origin() {
        return Optional.of(incomeOrigin);
    }

    @Override
    public Optional<Purchase> purchase() {
        return Optional.empty();
    }

    @Override
    public Optional<DebtTerms> terms() {
        return Optional.empty();
    }

    @Override
    public Optional<OperationId> settledDebt() {
        return Optional.empty();
    }

    @Override
    public Optional<OperationId> refundedExpense() {
        return Optional.empty();
    }

    @Override
    public boolean needsTitle() {
        return true;
    }
}
