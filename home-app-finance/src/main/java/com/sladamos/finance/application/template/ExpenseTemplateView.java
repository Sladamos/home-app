package com.sladamos.finance.application.template;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "FinanceExpenseTemplateView",
        requiredProperties = {"id", "title", "shop", "amount", "accountId", "kindId", "purpose"})
public record ExpenseTemplateView(
        UUID id, String title, String shop, long amount, UUID accountId, UUID kindId, ExpensePurpose purpose) {}
