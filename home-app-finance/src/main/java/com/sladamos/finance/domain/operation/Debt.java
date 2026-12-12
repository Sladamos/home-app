package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.exception.FinanceRuleViolationException;
import java.util.List;

public record Debt(Operation loan, List<Operation> settlements) {

    public Debt {
        settlements = List.copyOf(settlements);
        DebtTerms terms =
                loan.flow().terms().orElseThrow(() -> new FinanceRuleViolationException("finance.debt.unknown"));
        ensure(!terms.isDueBefore(loan.note().date()), "finance.debt.due");
        ensure(
                settlements.stream().allMatch(settlement -> isInDirectionOf(loan, settlement)),
                "finance.debt.direction");
        ensure(settlements.stream().noneMatch(settlement -> isEarlierThan(loan, settlement)), "finance.debt.tooEarly");
        ensure(
                settlements.stream().allMatch(settlement -> isConvertedInPlace(loan, settlement)),
                "finance.debt.conversion");
        long settled = settlements.stream()
                .mapToLong(settlement -> settlement.flow().amount().cents())
                .sum();
        ensure(settled <= loan.flow().amount().cents(), "finance.debt.tooMuch");
    }

    private boolean isInDirectionOf(Operation checkedLoan, Operation settlement) {
        boolean lent = checkedLoan.flow().type() == OperationType.LENT;
        OperationType withMoney = lent ? OperationType.RETURNED : OperationType.PAID_BACK;
        OperationType type = settlement.flow().type();
        return type == withMoney || type == OperationType.EXPENSE;
    }

    private boolean isEarlierThan(Operation checkedLoan, Operation settlement) {
        return settlement.note().date().isBefore(checkedLoan.note().date());
    }

    private boolean isConvertedInPlace(Operation checkedLoan, Operation settlement) {
        boolean converted = checkedLoan.flow().type() == OperationType.LENT
                && settlement.flow().type() == OperationType.EXPENSE;
        if (!converted) {
            return true;
        }
        return settlement.note().date().equals(checkedLoan.note().date())
                && settlement.flow().from().equals(checkedLoan.flow().from());
    }

    private void ensure(boolean fitting, String messageKey) {
        if (!fitting) {
            throw new FinanceRuleViolationException(messageKey);
        }
    }
}
