package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.YearMonth

class MonthDays(private val month: YearMonth) {

    private val daysInWeek = 7

    fun weeks(): List<List<LocalDate?>> {
        val emptyBefore = month.atDay(1).dayOfWeek.value - 1
        val cells = List(emptyBefore) { null } + (1..month.lengthOfMonth()).map { day -> month.atDay(day) }
        return cells.chunked(daysInWeek).map { week -> week + List(daysInWeek - week.size) { null } }
    }
}
