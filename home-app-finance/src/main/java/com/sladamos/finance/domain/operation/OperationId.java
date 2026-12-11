package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record OperationId(UUID value) {

    public OperationId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.operationId");
        }
    }
}
