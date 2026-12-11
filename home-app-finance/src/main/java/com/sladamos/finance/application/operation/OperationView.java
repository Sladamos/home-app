package com.sladamos.finance.application.operation;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "FinanceOperationView",
        requiredProperties = {"id", "date", "title", "description", "flow"})
public record OperationView(UUID id, LocalDate date, String title, String description, MoneyFlowView flow) {}
