package com.sladamos.finance.application.account;

import com.sladamos.finance.domain.account.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(
        name = "FinanceAccountView",
        requiredProperties = {"id", "name", "icon", "type", "archived"})
public record AccountView(UUID id, String name, String icon, AccountType type, boolean archived) {}
