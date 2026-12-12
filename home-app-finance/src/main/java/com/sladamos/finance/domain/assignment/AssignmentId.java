package com.sladamos.finance.domain.assignment;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record AssignmentId(UUID value) {

    public AssignmentId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.assignmentId");
        }
    }
}
