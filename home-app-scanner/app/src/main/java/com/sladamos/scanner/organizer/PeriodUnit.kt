package com.sladamos.scanner.organizer

import java.time.LocalDate

enum class PeriodUnit {
    HOUR,
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    fun plus(date: LocalDate, count: Long): LocalDate {
        return when (this) {
            HOUR -> date.atStartOfDay().plusHours(count).toLocalDate()
            DAY -> date.plusDays(count)
            WEEK -> date.plusWeeks(count)
            MONTH -> date.plusMonths(count)
            YEAR -> date.plusYears(count)
        }
    }
}
