package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "PutFinanceMonthlyLimitsRequest",
        description = "Amounts for one month in grosze; whatever is not sent has no limit")
public record PutMonthlyLimitsRequest(Long want, List<PutKindLimitRequest> kinds) {}
