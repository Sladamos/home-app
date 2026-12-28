package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalTime

data class AgendaTask(
    val id: String,
    val title: String,
    val description: String,
    val due: TaskDue?,
    val recurrence: TaskRecurrence?,
    val reminder: TaskReminder?,
    val nextDate: LocalDate?,
    val lastDoneOn: LocalDate?,
    val nextTime: LocalTime? = null,
) {

    fun isOverdue(today: LocalDate): Boolean = due != null && due.date.isBefore(today)
}
