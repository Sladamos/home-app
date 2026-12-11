package com.sladamos.finance.api.request;

import com.sladamos.finance.domain.kind.HighlightMode;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(name = "PutFinanceHighlightedKindsRequest")
public record PutHighlightedKindsRequest(HighlightMode mode, List<UUID> kindIds) {}
