package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "BookFinanceRecurringMonthRequest", description = "What really happened in a month, in grosze")
public record BookRecurringMonthRequest(LocalDate date, Long amount) {}
