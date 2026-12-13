package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "FinanceRecurringExpenseView",
        requiredProperties = {
            "id",
            "title",
            "amount",
            "accountId",
            "kindId",
            "purpose",
            "startDate",
            "dayOfMonth",
            "nextDate"
        })
public record RecurringExpenseView(
        UUID id,
        String title,
        long amount,
        UUID accountId,
        UUID kindId,
        ExpensePurpose purpose,
        LocalDate startDate,
        int dayOfMonth,
        LocalDate nextDate) {}
