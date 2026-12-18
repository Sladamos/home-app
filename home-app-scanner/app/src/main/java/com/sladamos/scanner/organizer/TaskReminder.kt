package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class TaskReminder(val before: TaskInterval, val repeatEveryDays: Int?) {

    fun latestMoment(day: LocalDate, due: TaskDue, usualHour: LocalTime): LocalDateTime? {
        val first = before.before(due.date)
        val daysSinceFirst = ChronoUnit.DAYS.between(first, day)
        if (daysSinceFirst < 0) {
            return null
        }
        val latestDay = if (repeatEveryDays == null) first else day.minusDays(daysSinceFirst % repeatEveryDays)
        val onTheDay = before.count == 0
        val hour = if (onTheDay) due.time ?: usualHour else usualHour
        return latestDay.atTime(hour)
    }
}
