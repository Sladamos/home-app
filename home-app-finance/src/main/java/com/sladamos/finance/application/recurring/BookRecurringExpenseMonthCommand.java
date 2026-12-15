package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.RecurringExpenseId;

public record BookRecurringExpenseMonthCommand(RecurringExpenseId id, BookedMonth bookedMonth) {}
