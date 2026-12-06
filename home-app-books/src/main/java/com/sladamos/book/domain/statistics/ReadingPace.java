package com.sladamos.book.domain.statistics;

import java.math.BigDecimal;

public enum ReadingPace {
    SLOW(new BigDecimal("2.0")),
    AVERAGE(new BigDecimal("1.5")),
    FAST(new BigDecimal("1.0"));

    private final BigDecimal minutesPerPage;

    ReadingPace(BigDecimal minutesPerPage) {
        this.minutesPerPage = minutesPerPage;
    }

    public BigDecimal minutesPerPage() {
        return minutesPerPage;
    }
}
