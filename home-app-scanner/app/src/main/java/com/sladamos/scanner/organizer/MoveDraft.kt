package com.sladamos.scanner.organizer

import java.time.LocalDate

data class MoveDraft(val from: LocalDate?, val date: LocalDate?, val wholeSchedule: Boolean) {

    val changed = date != from || wholeSchedule

    val newDate = date?.takeIf { chosen -> chosen != from }

    fun shift(count: Long, unit: PeriodUnit): MoveDraft = copy(date = date?.let { shown -> unit.plus(shown, count) })
}
