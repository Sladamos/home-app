package com.sladamos.finance.application.template;

import com.sladamos.finance.domain.template.ExpenseTemplateDetails;
import com.sladamos.finance.domain.template.ExpenseTemplateId;

public record PutExpenseTemplateCommand(ExpenseTemplateId id, ExpenseTemplateDetails details) {}
