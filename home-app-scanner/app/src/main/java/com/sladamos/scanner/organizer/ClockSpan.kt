package com.sladamos.scanner.organizer

data class ClockSpan(val minutes: Int) {

    private val minutesInHour = 60

    val wholeHours: Int? = if (minutes % minutesInHour == 0) minutes / minutesInHour else null
}
