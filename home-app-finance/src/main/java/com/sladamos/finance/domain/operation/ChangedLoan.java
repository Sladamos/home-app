package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.account.AccountId;
import java.util.List;
import java.util.Optional;

public record ChangedLoan(Operation loan, List<Operation> settlements) {

    public Debt debt() {
        List<Operation> moved = settlements.stream().map(this::movedWithTheLoan).toList();
        return new Debt(loan, moved);
    }

    private Operation movedWithTheLoan(Operation settlement) {
        Optional<Purchase> converted = settlement.flow().purchase();
        if (loan.flow().type() != OperationType.LENT || converted.isEmpty()) {
            return settlement;
        }
        AccountId account = loan.flow().from().orElseThrow();
        OperationNote current = settlement.note();
        OperationNote note = new OperationNote(loan.note().date(), current.title(), current.description());
        DebtExpense expense = new DebtExpense(account, converted.get(), loan.id());
        return new Operation(settlement.id(), note, expense);
    }
}
