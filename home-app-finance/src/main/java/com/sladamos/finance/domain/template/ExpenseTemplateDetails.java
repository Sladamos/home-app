package com.sladamos.finance.domain.template;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import com.sladamos.finance.domain.operation.ExpensePart;
import com.sladamos.finance.domain.operation.OperationNote;
import com.sladamos.finance.domain.operation.Purchase;

public record ExpenseTemplateDetails(String title, String shop, AccountId accountId, ExpensePart part) {

    public ExpenseTemplateDetails {
        title = title == null ? "" : title.strip();
        shop = shop == null ? "" : shop.strip();
        if (title.isEmpty() || title.length() > OperationNote.MAX_TITLE_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.title");
        }
        if (shop.length() > Purchase.MAX_SHOP_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.text");
        }
    }
}
