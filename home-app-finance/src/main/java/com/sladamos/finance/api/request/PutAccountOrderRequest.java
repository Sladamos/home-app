package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(name = "PutFinanceAccountOrderRequest")
public record PutAccountOrderRequest(List<UUID> accountIds) {}
