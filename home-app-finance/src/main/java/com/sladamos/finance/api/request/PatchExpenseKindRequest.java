package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PatchFinanceExpenseKindRequest")
public record PatchExpenseKindRequest(String name, String icon, ExpensePurpose purpose, Boolean archived) {}
