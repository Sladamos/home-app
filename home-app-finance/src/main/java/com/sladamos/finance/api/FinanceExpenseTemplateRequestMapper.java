package com.sladamos.finance.api;

import com.sladamos.finance.api.request.PutExpenseTemplateRequest;
import com.sladamos.finance.application.template.PutExpenseTemplateCommand;
import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.kind.ExpenseKindId;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.template.ExpenseTemplateDetails;
import com.sladamos.finance.domain.template.ExpenseTemplateId;
import org.springframework.stereotype.Component;

@Component
public class FinanceExpenseTemplateRequestMapper {

    public PutExpenseTemplateCommand putExpenseTemplateCommand(
            ExpenseTemplateId id, PutExpenseTemplateRequest request) {
        if (request.amount() == null) {
            throw new InvalidFinanceValueException("finance.validation.amount");
        }
        AccountId accountId = new AccountId(request.accountId());
        ExpenseKindId kindId = new ExpenseKindId(request.kindId());
        MoneyAmount amount = new MoneyAmount(request.amount());
        ExpensePart part = new ExpensePart(kindId, request.purpose(), "", amount);
        ExpenseTemplateDetails details = new ExpenseTemplateDetails(request.title(), request.shop(), accountId, part);
        return new PutExpenseTemplateCommand(id, details);
    }
}
