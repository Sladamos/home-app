package com.sladamos.scanner.organizer

import java.time.LocalDateTime
import java.time.LocalTime

data class ReminderStart(val before: TaskInterval, val minutesBefore: Int?) {

    fun first(due: TaskDue, usualHour: LocalTime): LocalDateTime {
        val day = before.before(due.date)
        val hourOfTask = if (before.count == 0) due.time else null
        return hourOfTask?.let { time -> day.atTime(time).minusMinutes((minutesBefore ?: 0).toLong()) }
            ?: day.atTime(usualHour)
    }
}
