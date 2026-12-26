package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import java.util.Optional;

public record BoughtForMe(Purchase bought, DebtTerms debtTerms) implements MoneyFlow {

    @Override
    public OperationType type() {
        return OperationType.BORROWED;
    }

    @Override
    public MoneyAmount amount() {
        return bought.total();
    }

    @Override
    public Optional<AccountId> from() {
        return Optional.empty();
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
        return Optional.of(debtTerms);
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
        return false;
    }
}
