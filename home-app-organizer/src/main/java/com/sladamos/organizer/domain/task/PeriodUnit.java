package com.sladamos.organizer.domain.task;

import java.time.LocalDate;

public enum PeriodUnit {
    DAY,
    WEEK,
    MONTH,
    YEAR;

    public LocalDate plus(LocalDate date, int count) {
        return switch (this) {
            case DAY -> date.plusDays(count);
            case WEEK -> date.plusWeeks(count);
            case MONTH -> date.plusMonths(count);
            case YEAR -> date.plusYears(count);
        };
    }

    public boolean keepsDayOfMonth() {
        return this == MONTH || this == YEAR;
    }
}
