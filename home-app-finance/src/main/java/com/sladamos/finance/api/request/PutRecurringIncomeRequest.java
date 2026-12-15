package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.operation.IncomeSource;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(name = "PutFinanceRecurringIncomeRequest", description = "An income expected every month, in grosze")
public record PutRecurringIncomeRequest(
        String title,
        Long amount,
        UUID accountId,
        IncomeSource source,
        LocalDate startDate,
        Integer dayOfMonth,
        @Schema(description = "Where a removed recurring income goes on, so earlier months do not wait again")
                LocalDate resumedFrom)
        implements RecurringPlanRequest {}
