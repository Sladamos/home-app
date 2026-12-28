package com.sladamos.organizer.domain.task;

import java.time.LocalDate;

public enum PeriodUnit {
    HOUR,
    DAY,
    WEEK,
    MONTH,
    YEAR;

    public LocalDate plus(LocalDate date, int count) {
        return switch (this) {
            case HOUR -> date.atStartOfDay().plusHours(count).toLocalDate();
            case DAY -> date.plusDays(count);
            case WEEK -> date.plusWeeks(count);
            case MONTH -> date.plusMonths(count);
            case YEAR -> date.plusYears(count);
        };
    }

    public boolean countsHours() {
        return this == HOUR;
    }

    public boolean keepsDayOfMonth() {
        return this == MONTH || this == YEAR;
    }
}
