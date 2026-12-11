package com.sladamos.finance.application.kind;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.kind.ExpensePurpose;

public record PatchExpenseKindCommand(
        ExpenseKindId id, FinanceName name, FinanceIcon icon, ExpensePurpose purpose, Boolean archived) {}
