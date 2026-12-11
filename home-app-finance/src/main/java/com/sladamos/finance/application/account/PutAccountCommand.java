package com.sladamos.finance.application.account;

import com.sladamos.finance.domain.account.AccountDetails;
import com.sladamos.finance.domain.account.AccountId;

public record PutAccountCommand(AccountId id, AccountDetails details) {}
