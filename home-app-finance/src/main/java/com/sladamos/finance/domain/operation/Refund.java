package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import java.util.Optional;

public record Refund(AccountId account, Purchase returnedGoods, OperationId expenseId) implements MoneyFlow {

    @Override
    public OperationType type() {
        return OperationType.REFUND;
    }

    @Override
    public MoneyAmount amount() {
        return returnedGoods.total();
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
        return Optional.empty();
    }

    @Override
    public Optional<Purchase> purchase() {
        return Optional.of(returnedGoods);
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
        return Optional.of(expenseId);
    }

    @Override
    public boolean needsTitle() {
        return false;
    }
}
