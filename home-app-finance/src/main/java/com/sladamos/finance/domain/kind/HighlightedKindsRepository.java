package com.sladamos.finance.domain.kind;

public interface HighlightedKindsRepository {

    HighlightedKinds current();

    void save(HighlightedKinds highlightedKinds);
}
