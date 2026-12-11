package com.sladamos.finance.application.kind;

import com.sladamos.finance.domain.kind.HighlightMode;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(
        name = "FinanceHighlightedKindsView",
        requiredProperties = {"mode", "kindIds"})
public record HighlightedKindsView(HighlightMode mode, List<UUID> kindIds) {}
