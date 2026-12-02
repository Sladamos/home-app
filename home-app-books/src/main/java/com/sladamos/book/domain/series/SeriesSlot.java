package com.sladamos.book.domain.series;

public enum SeriesSlot {
    PART,
    EXTRA_BEFORE_FIRST,
    EXTRA_AFTER_PART,
    EXTRA_AT_END,
    UNNUMBERED;

    public boolean numbered() {
        return this == PART || this == EXTRA_AFTER_PART;
    }
}
