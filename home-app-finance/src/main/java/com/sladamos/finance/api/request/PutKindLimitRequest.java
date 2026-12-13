package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "PutFinanceKindLimitRequest")
public record PutKindLimitRequest(UUID kindId, Long amount) {}
