package com.sladamos.finance.domain.phone;

import java.time.LocalDate;

public record PhoneExpense(PhoneExpenseId id, String text, LocalDate writtenOn) {}
