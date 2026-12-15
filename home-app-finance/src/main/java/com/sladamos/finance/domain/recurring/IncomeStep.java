package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpensePurpose;

public record IncomeStep(IncomeStepType type, MoneyAmount amount, AccountId accountId, ExpensePurpose purpose) {

    public IncomeStep {
        if (type == null) {
            throw new InvalidFinanceValueException("finance.validation.stepType");
        }
        if (amount == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        if (type == IncomeStepType.TRANSFER && accountId == null) {
            throw new InvalidFinanceValueException("finance.validation.account");
        }
        if (type == IncomeStepType.ASSIGNMENT && purpose == null) {
            throw new InvalidFinanceValueException("finance.validation.purpose");
        }
        accountId = type == IncomeStepType.TRANSFER ? accountId : null;
        purpose = type == IncomeStepType.ASSIGNMENT ? purpose : null;
    }

    public boolean isTransfer() {
        return type == IncomeStepType.TRANSFER;
    }

    public boolean isAssignment() {
        return type == IncomeStepType.ASSIGNMENT;
    }
}
