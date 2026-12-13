package com.sladamos.finance.application.goal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "FinanceGoalEntryView",
        requiredProperties = {"id", "amount", "date"})
public record GoalEntryView(UUID id, long amount, LocalDate date) {}
