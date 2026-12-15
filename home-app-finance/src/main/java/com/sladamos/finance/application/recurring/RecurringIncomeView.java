package com.sladamos.finance.application.recurring;

import com.sladamos.finance.domain.operation.IncomeSource;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "FinanceRecurringIncomeView",
        requiredProperties = {
            "id",
            "title",
            "amount",
            "accountId",
            "source",
            "startDate",
            "dayOfMonth",
            "nextDate",
            "steps"
        })
public record RecurringIncomeView(
        UUID id,
        String title,
        long amount,
        UUID accountId,
        IncomeSource source,
        LocalDate startDate,
        int dayOfMonth,
        LocalDate nextDate,
        List<IncomeStepView> steps) {}
