package com.sladamos.finance.domain.contents;

import com.sladamos.finance.domain.kind.HighlightedKinds;
import com.sladamos.finance.domain.limit.MonthlyLimits;

public record FinanceSettings(HighlightedKinds highlightedKinds, MonthlyLimits monthlyLimits, FinancePlans plans) {}
