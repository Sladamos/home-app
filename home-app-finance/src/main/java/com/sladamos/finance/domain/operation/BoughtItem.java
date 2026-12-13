package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpensePurpose;

public record BoughtItem(ExpenseKindId kindId, ExpensePurpose purpose, String name) {}
