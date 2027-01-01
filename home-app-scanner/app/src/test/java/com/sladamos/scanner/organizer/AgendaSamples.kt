package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalTime

class AgendaSamples {

    val today: LocalDate = LocalDate.of(2026, 12, 18)
    private val usualHour = LocalTime.of(8, 0)

    fun undated(id: String): AgendaTask = AgendaTask(id, id, "", null, null, null, null, null)

    fun task(id: String, days: Long): AgendaTask = undated(id).copy(due = TaskDue(today.plusDays(days), null))

    fun reminded(id: String, days: Long): AgendaTask = task(id, days).copy(reminder = once(0, PeriodUnit.DAY))

    fun important(id: String, days: Long): AgendaTask {
        return task(id, days).copy(reminder = once(0, PeriodUnit.DAY).copy(important = true))
    }

    fun monthly(id: String, days: Long): AgendaTask {
        val day = today.plusDays(days)
        val recurrence =
            TaskRecurrence(RecurrenceKind.FIXED, TaskInterval(1, PeriodUnit.MONTH), TaskSchedule(day, day.dayOfMonth))
        return task(id, days).copy(recurrence = recurrence, nextDate = day.plusMonths(1))
    }

    fun agenda(vararg tasks: AgendaTask): Agenda = 
        Agenda(usualHour, null, tasks.toList(), emptyList(), emptyList())

    fun once(count: Int, unit: PeriodUnit): TaskReminder {
        return TaskReminder(ReminderStart(TaskInterval(count, unit), null), ReminderRepeat(null, null))
    }

    fun byTheClock(minutesBefore: Int?, everyMinutes: Int?): TaskReminder {
        val start = ReminderStart(TaskInterval(0, PeriodUnit.DAY), minutesBefore)
        return TaskReminder(start, ReminderRepeat(null, everyMinutes))
    }
}
