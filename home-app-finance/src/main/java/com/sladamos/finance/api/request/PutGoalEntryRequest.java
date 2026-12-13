package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutFinanceGoalEntryRequest")
public record PutGoalEntryRequest(Long amount, LocalDate date) {}
