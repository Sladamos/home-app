package com.sladamos.finance.application.limit;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "FinanceMonthlyLimitsView",
        description = "Amounts for one month in grosze; kinds without a limit are not listed",
        requiredProperties = {"kinds"})
public record MonthlyLimitsView(Long want, List<KindLimitView> kinds) {}
