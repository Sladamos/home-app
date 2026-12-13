package com.sladamos.finance.application.assignment;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "FinanceAssignmentView",
        requiredProperties = {"id", "accountId", "purpose", "amount", "date"})
public record AssignmentView(UUID id, UUID accountId, ExpensePurpose purpose, long amount, LocalDate date) {}
