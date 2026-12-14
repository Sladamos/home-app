package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "PutFinanceExpenseTemplateRequest", description = "An expense to fill in again, in grosze")
public record PutExpenseTemplateRequest(
        String title, String shop, Long amount, UUID accountId, UUID kindId, ExpensePurpose purpose) {}
