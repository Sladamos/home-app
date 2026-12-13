package com.sladamos.finance.application.limit;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "FinanceKindLimitView",
        requiredProperties = {"kindId", "amount"})
public record KindLimitView(UUID kindId, long amount) {}
