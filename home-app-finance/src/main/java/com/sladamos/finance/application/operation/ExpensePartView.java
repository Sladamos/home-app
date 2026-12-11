package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "FinanceExpensePartView",
        requiredProperties = {"kindId", "purpose", "name", "amount"})
public record ExpensePartView(UUID kindId, ExpensePurpose purpose, String name, long amount) {}
