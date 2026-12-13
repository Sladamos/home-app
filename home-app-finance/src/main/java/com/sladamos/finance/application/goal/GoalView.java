package com.sladamos.finance.application.goal;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "FinanceGoalView",
        requiredProperties = {"id", "name", "target", "startDate", "entries"})
public record GoalView(
        UUID id, String name, long target, LocalDate startDate, LocalDate deadline, List<GoalEntryView> entries) {}
