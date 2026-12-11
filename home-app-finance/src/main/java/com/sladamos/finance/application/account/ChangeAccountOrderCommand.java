package com.sladamos.finance.application.account;

import com.sladamos.finance.domain.account.AccountId;
import java.util.List;

public record ChangeAccountOrderCommand(List<AccountId> order) {

    public ChangeAccountOrderCommand {
        order = List.copyOf(order);
    }
}
