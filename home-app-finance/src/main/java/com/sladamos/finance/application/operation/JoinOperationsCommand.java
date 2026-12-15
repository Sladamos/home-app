package com.sladamos.finance.application.operation;

import com.sladamos.finance.domain.operation.OperationId;

public record JoinOperationsCommand(OperationId keptId, OperationId joinedId) {}
