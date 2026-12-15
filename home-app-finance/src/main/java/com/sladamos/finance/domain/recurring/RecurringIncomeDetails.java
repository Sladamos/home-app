package com.sladamos.finance.domain.recurring;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.operation.IncomeSource;
import com.sladamos.finance.domain.operation.OperationNote;
import java.util.List;

public record RecurringIncomeDetails(
        String title, AccountId accountId, MoneyAmount amount, IncomeSource source, List<IncomeStep> steps) {

    public static final int MAX_STEPS = 20;

    public RecurringIncomeDetails {
        title = title == null ? "" : title.strip();
        if (title.isEmpty() || title.length() > OperationNote.MAX_TITLE_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.title");
        }
        source = source == null ? IncomeSource.OTHER : source;
        steps = steps == null ? List.of() : List.copyOf(steps);
        if (steps.size() > MAX_STEPS) {
            throw new InvalidFinanceValueException("finance.validation.steps");
        }
        boolean toItself = steps.stream()
                .anyMatch(step -> step.isTransfer() && step.accountId().equals(accountId));
        if (toItself) {
            throw new InvalidFinanceValueException("finance.operation.sameAccount");
        }
        long stepsTotal =
                steps.stream().mapToLong(step -> step.amount().cents()).sum();
        if (amount != null && stepsTotal > amount.cents()) {
            throw new InvalidFinanceValueException("finance.recurring.stepsAboveIncome");
        }
    }

    public RecurringIncomeDetails forMonth(MoneyAmount monthAmount, List<IncomeStep> monthSteps) {
        return new RecurringIncomeDetails(title, accountId, monthAmount, source, monthSteps);
    }
}
