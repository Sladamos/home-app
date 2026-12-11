package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.account.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PutFinanceAccountRequest")
public record PutAccountRequest(String name, String icon, AccountType type) {}
