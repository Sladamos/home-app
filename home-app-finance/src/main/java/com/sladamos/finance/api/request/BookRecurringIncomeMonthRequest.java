package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

public record BookRecurringIncomeMonthRequest(
        LocalDate date,
        Long amount,
        @Schema(description = "The steps for this month only; without them the planned steps are taken")
                List<IncomeStepRequest> steps) {}
