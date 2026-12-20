package com.sladamos.scanner.organizer

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderTimes(private val first: LocalDateTime, private val repeat: ReminderRepeat) {

    fun on(day: LocalDate, quietHours: QuietHours?): List<LocalDateTime> {
        val beforeThatDay = latestUntil(day.atStartOfDay().minusNanos(1))
        val start = if (beforeThatDay == null) first else next(beforeThatDay)
        return generateSequence(start) { moment -> next(moment) }
            .takeWhile { moment -> !moment.toLocalDate().isAfter(day) }
            .filter { moment -> moment == first || !quiet(moment, quietHours) }
            .toList()
    }

    fun missedUntil(now: LocalDateTime, quietHours: QuietHours?): List<LocalDateTime> {
        val latest = latestUntil(now) ?: return emptyList()
        if (!repeat.byTheClock) {
            return listOf(latest)
        }
        val silenced = quietHours?.passedBetween(latest, now) ?: false
        return if (silenced) listOf(first) else listOf(first, latest).distinct()
    }

    private fun latestUntil(moment: LocalDateTime): LocalDateTime? {
        if (moment.isBefore(first)) {
            return null
        }
        val step = repeat.step ?: return first
        val passedSteps = Duration.between(first, moment).toMinutes() / step.toMinutes()
        return first.plus(step.multipliedBy(passedSteps))
    }

    private fun next(moment: LocalDateTime): LocalDateTime? = repeat.step?.let { step -> moment.plus(step) }

    private fun quiet(moment: LocalDateTime, quietHours: QuietHours?): Boolean {
        return repeat.byTheClock && quietHours != null && quietHours.cover(moment.toLocalTime())
    }
}
