package com.sladamos.scanner.organizer

import java.time.LocalTime

class SentenceHour {

    private val hourAtTheEnd = Regex("""(?:^|\s+)o (\d{1,2}:\d{2})$""")

    fun hourIn(sentence: String): LocalTime? {
        val hour = hourAtTheEnd.find(sentence.trim())?.groupValues?.get(1) ?: return null
        val (hours, minutes) = hour.split(":").map { number -> number.toInt() }
        return if (hours < 24 && minutes < 60) LocalTime.of(hours, minutes) else null
    }

    fun with(sentence: String, time: LocalTime?): String {
        val withoutHour = sentence.trim().replace(hourAtTheEnd, "")
        return if (time == null) withoutHour else "$withoutHour o ${time.hour}:${"%02d".format(time.minute)}".trim()
    }
}
