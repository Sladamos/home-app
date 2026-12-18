package com.sladamos.scanner.organizer

import java.time.LocalDate

class AgendaSections(agenda: Agenda, today: LocalDate) {

    val overdue = agenda.tasks.filter { task -> task.isOverdue(today) }

    val days = daysOf(agenda, today)

    val undated = agenda.tasks.filter { task -> task.due == null }

    private fun daysOf(agenda: Agenda, today: LocalDate): List<AgendaDay> {
        val tasksByDay = agenda.tasks
            .filter { task -> task.due != null && !task.isOverdue(today) }
            .groupBy { task -> task.due?.date ?: today }
        val dates = if (agenda.doneToday.isEmpty()) tasksByDay.keys else tasksByDay.keys + today
        return dates.sorted().map { date ->
            AgendaDay(date, tasksByDay[date].orEmpty(), if (date == today) agenda.doneToday else emptyList())
        }
    }
}
