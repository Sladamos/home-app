package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.recurring.MonthlyRhythm;
import com.sladamos.finance.domain.recurring.RecurringExpenseDetails;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;
import java.time.LocalDate;

public record PutRecurringExpenseCommand(
        RecurringExpenseId id, RecurringExpenseDetails details, MonthlyRhythm rhythm, LocalDate resumedFrom) {}
