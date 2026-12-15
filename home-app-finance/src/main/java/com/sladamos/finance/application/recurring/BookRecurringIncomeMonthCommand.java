package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;

public record BookRecurringIncomeMonthCommand(RecurringIncomeId id, BookedMonth bookedMonth) {}
