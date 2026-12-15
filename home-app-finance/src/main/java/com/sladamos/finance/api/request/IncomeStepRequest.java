package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import com.sladamos.finance.domain.recurring.IncomeStepType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

public record IncomeStepRequest(
        IncomeStepType type,
        Long amount,
        @Schema(description = "The account a transfer goes to") UUID accountId,
        @Schema(description = "What an assignment is for") ExpensePurpose purpose) {}
