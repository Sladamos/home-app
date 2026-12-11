package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "FinanceExpensePartRequest")
public record ExpensePartRequest(UUID kindId, ExpensePurpose purpose, String name, Long amount) {}
