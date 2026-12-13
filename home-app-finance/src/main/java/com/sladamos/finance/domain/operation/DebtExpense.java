package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import java.util.Optional;

public record DebtExpense(AccountId account, Purchase bought, OperationId debtId) implements MoneyFlow {

    @Override
    public OperationType type() {
        return OperationType.EXPENSE;
    }

    @Override
    public MoneyAmount amount() {
        return bought.total();
    }

    @Override
    public Optional<AccountId> from() {
        return Optional.of(account);
    }

    @Override
    public Optional<AccountId> to() {
        return Optional.empty();
    }

    @Override
    public Optional<IncomeOrigin> origin() {
        return Optional.empty();
    }

    @Override
    public Optional<Purchase> purchase() {
        return Optional.of(bought);
    }

    @Override
    public Optional<DebtTerms> terms() {
        return Optional.empty();
    }

    @Override
    public Optional<OperationId> settledDebt() {
        return Optional.of(debtId);
    }

    @Override
    public Optional<OperationId> refundedExpense() {
        return Optional.empty();
    }

    @Override
    public boolean needsTitle() {
        return false;
    }
}
