package com.sladamos.finance.application.kind;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "FinanceExpenseKindView",
        requiredProperties = {"id", "name", "icon", "purpose", "archived"})
public record ExpenseKindView(UUID id, String name, String icon, ExpensePurpose purpose, boolean archived) {}
