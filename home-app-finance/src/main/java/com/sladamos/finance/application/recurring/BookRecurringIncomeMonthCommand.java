package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.recurring.BookedMonth;
import com.sladamos.finance.domain.recurring.IncomeStep;
import com.sladamos.finance.domain.recurring.RecurringIncomeId;
import java.util.List;
import java.util.Optional;

public record BookRecurringIncomeMonthCommand(
        RecurringIncomeId id, BookedMonth bookedMonth, Optional<List<IncomeStep>> monthSteps) {}
