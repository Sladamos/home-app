package com.sladamos.scanner.organizer

import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

class TypedDayReader(private val today: LocalDate) : TypedReader<LocalDate> {

    private val yearFirst = Regex("""(\d{4})-(\d{1,2})-(\d{1,2})""")
    private val dayFirst = Regex("""(\d{1,2})[\s./-]+(\d{1,2})(?:[\s./-]+(\d{4}|\d{2}))?""")
    private val digits = Regex("""(\d{2})(\d{2})(\d{4}|\d{2})?""")
    private val digitsYearFirst = Regex("""(\d{4})(\d{2})(\d{2})""")
    private val nearestYears = 4
    private val firstDay = LocalDate.of(1900, 1, 1)
    private val lastDay = LocalDate.of(today.year + 20, 12, 31)

    override val wholeLength = 8

    override fun read(text: String): LocalDate? {
        val typed = text.trim()
        return dayFirst(typed) ?: yearFirst(typed)
    }

    private fun dayFirst(typed: String): LocalDate? {
        val match = dayFirst.matchEntire(typed) ?: digits.matchEntire(typed) ?: return null
        val (day, month, year) = match.destructured
        return when (year.length) {
            0 -> nearest(day, month)
            2 -> existing("20$year", month, day)
            else -> existing(year, month, day)
        }
    }

    private fun yearFirst(typed: String): LocalDate? {
        val match = yearFirst.matchEntire(typed) ?: digitsYearFirst.matchEntire(typed) ?: return null
        val (year, month, day) = match.destructured
        return existing(year, month, day)
    }

    private fun nearest(day: String, month: String): LocalDate? {
        val years = (today.year - nearestYears)..(today.year + nearestYears)
        return years.mapNotNull { year -> existing(year.toString(), month, day) }
            .minByOrNull { date -> abs(ChronoUnit.DAYS.between(today, date)) }
    }

    private fun existing(year: String, month: String, day: String): LocalDate? =
        try {
            LocalDate.of(year.toInt(), month.toInt(), day.toInt()).takeIf { date -> date in firstDay..lastDay }
        } catch (_: DateTimeException) {
            null
        }
}
