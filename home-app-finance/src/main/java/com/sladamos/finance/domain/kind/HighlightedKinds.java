package com.sladamos.finance.domain.kind;

import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.Set;
import java.util.stream.Collectors;

public record HighlightedKinds(HighlightMode mode, Set<ExpenseKindId> kindIds) {

    public static final int MAX_CHOSEN = 3;

    private static final String INVALID = "finance.validation.highlightedKinds";

    public HighlightedKinds {
        if (mode == null) {
            throw new InvalidFinanceValueException(INVALID);
        }
        boolean picksKinds = mode != HighlightMode.BIGGEST;
        if (picksKinds && (kindIds == null || kindIds.isEmpty())) {
            throw new InvalidFinanceValueException(INVALID);
        }
        if (mode == HighlightMode.CHOSEN && kindIds.size() > MAX_CHOSEN) {
            throw new InvalidFinanceValueException(INVALID);
        }
        kindIds = picksKinds ? Set.copyOf(kindIds) : Set.of();
    }

    public HighlightedKinds without(ExpenseKindId removed) {
        Set<ExpenseKindId> kept =
                kindIds.stream().filter(id -> !id.equals(removed)).collect(Collectors.toSet());
        HighlightMode keptMode = kept.isEmpty() ? HighlightMode.BIGGEST : mode;
        return new HighlightedKinds(keptMode, kept);
    }
}
