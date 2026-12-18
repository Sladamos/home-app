package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalTime

class AgendaSamples {

    val today: LocalDate = LocalDate.of(2026, 12, 18)
    private val usualHour = LocalTime.of(8, 0)
    private val onTheDay = TaskReminder(TaskInterval(0, PeriodUnit.DAY), null)

    fun undated(id: String): AgendaTask = AgendaTask(id, id, "", null, null, null, null, null)

    fun task(id: String, days: Long): AgendaTask = undated(id).copy(due = TaskDue(today.plusDays(days), null))

    fun reminded(id: String, days: Long): AgendaTask = task(id, days).copy(reminder = onTheDay)

    fun monthly(id: String, days: Long): AgendaTask {
        val day = today.plusDays(days)
        val recurrence =
            TaskRecurrence(RecurrenceKind.FIXED, TaskInterval(1, PeriodUnit.MONTH), TaskSchedule(day, day.dayOfMonth))
        return task(id, days).copy(recurrence = recurrence, nextDate = day.plusMonths(1))
    }

    fun agenda(vararg tasks: AgendaTask): Agenda = Agenda(usualHour, tasks.toList(), emptyList(), emptyList())
}
