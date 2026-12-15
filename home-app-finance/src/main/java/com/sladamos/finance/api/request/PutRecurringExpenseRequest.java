package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(name = "PutFinanceRecurringExpenseRequest", description = "An expense booked every month, in grosze")
public record PutRecurringExpenseRequest(
        String title,
        Long amount,
        UUID accountId,
        UUID kindId,
        ExpensePurpose purpose,
        LocalDate startDate,
        Integer dayOfMonth,
        @Schema(description = "Where a removed recurring expense goes on, so earlier months are not booked again")
                LocalDate resumedFrom)
        implements RecurringPlanRequest {}
