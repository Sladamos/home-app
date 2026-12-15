package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import com.sladamos.finance.domain.recurring.IncomeStepType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "FinanceIncomeStepView",
        requiredProperties = {"type", "amount"})
public record IncomeStepView(IncomeStepType type, long amount, UUID accountId, ExpensePurpose purpose) {}
