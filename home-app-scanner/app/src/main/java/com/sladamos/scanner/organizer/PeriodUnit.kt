package com.sladamos.scanner.organizer

import java.time.LocalDate

enum class PeriodUnit {
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    fun plus(date: LocalDate, count: Long): LocalDate {
        return when (this) {
            DAY -> date.plusDays(count)
            WEEK -> date.plusWeeks(count)
            MONTH -> date.plusMonths(count)
            YEAR -> date.plusYears(count)
        }
    }
}
