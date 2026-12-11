package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;

public record Operation(OperationId id, OperationNote note, MoneyFlow flow) {

    public Operation {
        if (flow.needsTitle() && note.title().isEmpty()) {
            throw new InvalidFinanceValueException("finance.validation.title");
        }
    }
}
