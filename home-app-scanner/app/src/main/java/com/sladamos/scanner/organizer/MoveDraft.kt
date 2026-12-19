package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalTime

data class MoveDraft(val from: TaskDue?, val date: LocalDate?, val time: LocalTime?, val wholeSchedule: Boolean) {

    val due = date?.let { chosen -> TaskDue(chosen, time) }

    val newDue = due?.takeIf { chosen -> chosen != from }

    val dateChanged = date != from?.date

    fun shift(count: Long, unit: PeriodUnit): MoveDraft = copy(date = date?.let { shown -> unit.plus(shown, count) })
}
