package com.sladamos.finance.domain.template;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.UUID;

public record ExpenseTemplateId(UUID value) {

    public ExpenseTemplateId {
        if (value == null) {
            throw new InvalidFinanceValueException("finance.validation.templateId");
        }
    }
}
