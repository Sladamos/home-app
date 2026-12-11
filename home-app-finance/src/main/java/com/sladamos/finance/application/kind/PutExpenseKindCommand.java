package com.sladamos.finance.application.kind;

import com.sladamos.finance.domain.kind.ExpenseKindDetails;
import com.sladamos.finance.domain.kind.ExpenseKindId;

public record PutExpenseKindCommand(ExpenseKindId id, ExpenseKindDetails details) {}
