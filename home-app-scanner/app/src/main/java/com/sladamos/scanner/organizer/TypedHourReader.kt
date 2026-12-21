package com.sladamos.scanner.organizer

import java.time.LocalTime

class TypedHourReader : TypedReader<LocalTime> {

    private val typedHour = Regex("""(\d{1,2})(?:[\s:.]?(\d{2}))?""")
    private val hours = 0..23
    private val minutes = 0..59

    override val wholeLength = 4

    override fun read(text: String): LocalTime? {
        val (hourText, minuteText) = typedHour.matchEntire(text.trim())?.destructured ?: return null
        val hour = hourText.toInt()
        val minute = minuteText.ifEmpty { "0" }.toInt()
        return if (hour in hours && minute in minutes) LocalTime.of(hour, minute) else null
    }
}
