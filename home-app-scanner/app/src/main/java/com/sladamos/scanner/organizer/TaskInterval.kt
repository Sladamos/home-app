package com.sladamos.scanner.organizer

import java.time.LocalDate

data class TaskInterval(val count: Int, val unit: PeriodUnit) {

    fun before(date: LocalDate): LocalDate = unit.plus(date, -count.toLong())
}
