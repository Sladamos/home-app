package com.sladamos.scanner.organizer

import java.time.Duration

data class ReminderRepeat(val everyDays: Int?, val everyMinutes: Int?) {

    val byTheClock = everyMinutes != null

    val step: Duration? = everyMinutes?.let { minutes -> Duration.ofMinutes(minutes.toLong()) }
        ?: everyDays?.let { days -> Duration.ofDays(days.toLong()) }
}
