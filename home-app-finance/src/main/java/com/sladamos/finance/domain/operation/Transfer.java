package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import java.util.Optional;

public record Transfer(AccountRoute route, MoneyAmount amount) implements MoneyFlow {

    @Override
    public OperationType type() {
        return OperationType.TRANSFER;
    }

    @Override
    public Optional<AccountId> from() {
        return Optional.of(route.from());
    }

    @Override
    public Optional<AccountId> to() {
        return Optional.of(route.to());
    }

    @Override
    public Optional<IncomeOrigin> origin() {
        return Optional.empty();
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
        return false;
    }
}
