package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;

public record PutRecurringExpenseCommand(
        RecurringExpenseId id, RecurringExpenseDetails details, PlannedRhythm plannedRhythm) {}
