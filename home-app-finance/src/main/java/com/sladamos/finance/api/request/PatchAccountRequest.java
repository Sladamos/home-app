package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.account.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PatchFinanceAccountRequest")
public record PatchAccountRequest(String name, String icon, AccountType type, Boolean archived) {}
