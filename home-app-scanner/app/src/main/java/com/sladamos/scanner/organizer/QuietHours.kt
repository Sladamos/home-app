package com.sladamos.scanner.organizer

import java.time.LocalDateTime
import java.time.LocalTime

data class QuietHours(val from: LocalTime, val to: LocalTime) {

    fun cover(time: LocalTime): Boolean {
        val started = time >= from
        val notFinished = time < to
        return if (from > to) started || notFinished else started && notFinished
    }

    fun passedBetween(earlier: LocalDateTime, later: LocalDateTime): Boolean {
        if (from == to) {
            return false
        }
        val startedThatDay = earlier.toLocalDate().atTime(from)
        val nextStart = if (startedThatDay.isAfter(earlier)) startedThatDay else startedThatDay.plusDays(1)
        return cover(earlier.toLocalTime()) || !nextStart.isAfter(later)
    }
}
