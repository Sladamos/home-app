package com.sladamos.finance.application.account;

import com.sladamos.finance.domain.FinanceIcon;
import com.sladamos.finance.domain.FinanceName;
import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.account.AccountType;

public record PatchAccountCommand(
        AccountId id, FinanceName name, FinanceIcon icon, AccountType type, Boolean archived) {}
