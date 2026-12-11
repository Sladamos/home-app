package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.operation.MoneyFlow;
import com.sladamos.finance.domain.operation.OperationId;
import java.time.LocalDate;

public record PatchOperationCommand(OperationId id, LocalDate date, String title, String description, MoneyFlow flow) {}
