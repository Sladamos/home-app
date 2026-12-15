package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.recurring.RecurringIncomeDetails;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;

public record PutRecurringIncomeCommand(
        RecurringIncomeId id, RecurringIncomeDetails details, PlannedRhythm plannedRhythm) {}
