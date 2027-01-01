package com.sladamos.scanner.organizer

import java.text.Normalizer
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * Reads the day, the hour, how often and when to remind out of a typed sentence. It follows the reading on the
 * computer rule by rule; task-sentences.json keeps both the same.
 */
class TaskSentenceReader {

    private class Word(val raw: String, val plain: String)

    private class Taken<T>(val value: T, val rest: List<Word>)

    private class TakenWithHour(val match: MatchResult?, val hour: String, val rest: List<Word>)

    private class FoundDay(val day: LocalDate, val byCalendar: Boolean, val hour: String)

    private class FoundRepeat(val match: MatchResult, val every: SentenceSpan?)

    private class DayReader(
        val pattern: String,
        val byCalendar: Boolean,
        val day: (MatchResult, LocalDate) -> LocalDate?,
    )

    private data class FoundRecurrence(
        val kind: RecurrenceKind,
        val every: SentenceSpan,
        val quietAtNight: Boolean = false,
        val fixedOnlyWithDay: Boolean = false,
        val dayOfMonth: Int? = null,
        val weekday: Int? = null,
        val hour: String = "",
    )

    private val units = listOf(
        SentenceUnit.DAY to "dni|dzien|dnia|days?",
        SentenceUnit.WEEK to "tydzien|tygodnie|tygodni|tyg|weeks?",
        SentenceUnit.MONTH to "miesiac|miesiaca|miesiace|miesiecy|mies|months?",
        SentenceUnit.YEAR to "rok|roku|lata|lat|years?",
    )
    private val unit = units.joinToString("|") { (_, names) -> names }
    private val clockUnits = listOf(
        SentenceUnit.MINUTE to "minute|minuty|minut|minutes?|min",
        SentenceUnit.HOUR to "godzine|godziny|godzin|godz|hours?|h",
    )
    private val hours = clockUnits[1].second
    private val halfAnHour = "pol godziny|half an hour"
    private val numbers = linkedMapOf(
        "a" to 1,
        "an" to 1,
        "one" to 1,
        "dwa" to 2,
        "dwie" to 2,
        "drugi" to 2,
        "two" to 2,
        "other" to 2,
        "trzy" to 3,
        "three" to 3,
        "cztery" to 4,
        "four" to 4,
        "piec" to 5,
        "five" to 5,
        "szesc" to 6,
        "six" to 6,
        "siedem" to 7,
        "seven" to 7,
    )
    private val number = "\\d{1,3}|" + numbers.keys.joinToString("|")
    private val clockUnit = clockUnits.joinToString("|") { (_, names) -> names }
    private val span = "(?:($number) ?)?($halfAnHour|$clockUnit|$unit)"
    private val days = units[0].second
    private val repeat = "(?:codziennie|daily|(?:co|every) (?:($number) ?)?($halfAnHour|$clockUnit|$days))"
    private val remind = "(?:przypomnij|przypominaj|remind me)"
    private val then = "(?:(?:i|a|potem|and|then) )*"
    private val onTheDay = "(?:w dniu|w dzien|on the day)(?: terminu)?"
    private val before = "(?:wczesniej|przed terminem|przed|before|earlier)"
    private val weekdays = listOf(
        "pn|pon|poniedzialek|poniedzialku|monday",
        "wt|wtorek|wtorku|tuesday",
        "sr|sroda|srode|srody|wednesday",
        "cz|czw|czwartek|czwartku|thursday",
        "pt|piatek|piatku|friday",
        "sb|sob|sobota|sobote|soboty|saturday",
        "nd|niedz|niedziela|niedziele|niedzieli|sunday",
    )
    private val weekday = weekdays.joinToString("|")
    private val months = listOf(
        "stycznia|january",
        "lutego|february",
        "marca|march",
        "kwietnia|april",
        "maja|may",
        "czerwca|june",
        "lipca|july",
        "sierpnia|august",
        "wrzesnia|september",
        "pazdziernika|october",
        "listopada|november",
        "grudnia|december",
    )
    private val month = months.joinToString("|")
    private val hour = "[01]?\\d|2[0-3]"
    private val partOfDay = "(?: (rano|wieczorem|po poludniu|am|pm))?"
    private val afterDone = "(?: (od zrobienia|od wykonania|after done))?"
    private val quietAtNight = Regex(" (?:nie w nocy|bez nocy|not at night) ")
    private val preposition = "(?:(?:w|we|na|do|on|by) )?"
    private val longestMonth = 31
    private val longestTitle = 200
    private val noon = 12
    private val afternoon = listOf("wieczorem", "po poludniu", "pm")
    private val space = "\\s\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"
    private val spaces = Regex("[$space]+")
    private val diacritics = Regex("\\p{Mn}|[\\^`\u00A8\u00B4]")
    private val edges = Regex("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$")
    private val titleEdges = Regex("^[$space,;\u2013-]+|[$space,;\u2013-]+$")

    private val dayReaders = listOf(
        relativeDay("pojutrze|the day after tomorrow", 2),
        relativeDay("dzis|dzisiaj|today", 0),
        relativeDay("jutro|tomorrow", 1),
        DayReader(" (?:za|in) (?:($number) )?($unit) ", false) { match, today ->
            plus(today, intervalOf(match.group(1), match.group(2).orEmpty()))
        },
        DayReader(" (\\d{4})-(\\d{1,2})-(\\d{1,2}) ", true) { match, _ ->
            existing(match.number(1), match.number(2), match.number(3))
        },
        DayReader(" $preposition(\\d{1,2}) ($month)(?: (\\d{4}))? ", true) { match, today ->
            writtenDay(Triple(match.number(1), placeOf(months, match.group(2).orEmpty()) + 1, match.number(3)), today)
        },
        DayReader(" $preposition(\\d{1,2})[./](\\d{1,2})(?:[./](\\d{4}))? ", true) { match, today ->
            writtenDay(Triple(match.number(1), match.number(2), match.number(3)), today)
        },
        DayReader(" $preposition($weekday) ", true) { match, today ->
            nextWeekday(placeOf(weekdays, match.group(1).orEmpty()), today)
        },
    )

    fun read(text: String, now: SentenceMoment): TaskSentence {
        val reminder = takeReminder(wordsOf(text))
        val repeated = takeRecurrence(reminder.rest)
        val day = takeDay(repeated.rest, now.day)
        val hour = takeHour(day.rest)
        val hourly = repeated.value?.every?.unit == SentenceUnit.HOUR
        val time = hour.value
            .ifEmpty { day.value?.hour.orEmpty() }
            .ifEmpty { repeated.value?.hour.orEmpty() }
            .ifEmpty { if (hourly) now.time else "" }
        val nextHour = if (hourly && hour.value.isNotEmpty()) dayOfHour(time, now) else null
        val date = day.value?.day ?: nextHour ?: startOf(repeated.value, now) ?: dayOfHour(time, now)
        return TaskSentence(
            titleOf(hour.rest),
            date?.let { known -> SentenceDue(known, time) },
            recurrenceOf(repeated.value, day.value),
            reminder.value ?: if (date != null) onTheDay() else null,
        )
    }

    private fun takeReminder(words: List<Word>): Taken<SentenceReminder?> {
        val earlier = takeRepeated(words, "$remind $span $before")
        if (earlier.value != null) {
            val match = earlier.value.match
            val reminder = SentenceReminder(spanOf(match.group(1), match.group(2).orEmpty()), earlier.value.every)
            return Taken(reminder, earlier.rest)
        }
        val onTheDayOnly = takeRepeated(words, "$remind $onTheDay")
        if (onTheDayOnly.value != null) {
            return Taken(onTheDay().copy(every = onTheDayOnly.value.every), onTheDayOnly.rest)
        }
        val repeating = take(words, Regex(" $remind $repeat "))
        val reminder = repeating.value?.let { match -> onTheDay().copy(every = repeatOf(match)) }
        return Taken(reminder, repeating.rest)
    }

    private fun takeRepeated(words: List<Word>, pattern: String): Taken<FoundRepeat?> {
        val repeated = take(words, Regex(" $pattern $then$repeat "))
        if (repeated.value != null) {
            return Taken(FoundRepeat(repeated.value, repeatOf(repeated.value)), repeated.rest)
        }
        val once = take(words, Regex(" $pattern "))
        return Taken(once.value?.let { match -> FoundRepeat(match, null) }, once.rest)
    }

    private fun repeatOf(match: MatchResult): SentenceSpan {
        val last = match.groups.size - 1
        val unitName = match.group(last)
        return if (unitName == null) SentenceSpan(1, SentenceUnit.DAY) else spanOf(match.group(last - 1), unitName)
    }

    private fun spanOf(count: String?, unitName: String): SentenceSpan {
        if (Regex(halfAnHour).matches(unitName)) {
            return SentenceSpan(30, SentenceUnit.MINUTE)
        }
        return SentenceSpan(countOf(count), unitIn(clockUnits + units, unitName))
    }

    private fun takeRecurrence(words: List<Word>): Taken<FoundRecurrence?> {
        val daily = take(words, Regex(" (?:codziennie|daily|every day) "))
        if (daily.value != null) {
            return Taken(FoundRecurrence(RecurrenceKind.AFTER_DONE, SentenceSpan(1, SentenceUnit.DAY)), daily.rest)
        }
        val onWeekday = takeRecurringWeekday(words)
        if (onWeekday.value != null) {
            return onWeekday
        }
        val onMonthDay = takeRecurringMonthDay(words)
        if (onMonthDay.value != null) {
            return onMonthDay
        }
        val hourly = takeHourly(words)
        return if (hourly.value != null) hourly else takeInterval(words)
    }

    private fun takeHourly(words: List<Word>): Taken<FoundRecurrence?> {
        val found = take(words, Regex(" (?:co|every) (?:($number) ?)?($hours)$afterDone "))
        val match = found.value ?: return Taken(null, words)
        val every = SentenceSpan(countOf(match.group(1)), SentenceUnit.HOUR)
        val kind = if (match.group(3) != null) RecurrenceKind.AFTER_DONE else RecurrenceKind.FIXED
        val repeated = FoundRecurrence(kind, every)
        val quiet = take(found.rest, quietAtNight)
        if (quiet.value == null) {
            return Taken(repeated, found.rest)
        }
        return Taken(repeated.copy(quietAtNight = true), quiet.rest)
    }

    private fun takeRecurringWeekday(words: List<Word>): Taken<FoundRecurrence?> {
        val found = takeWithHour(words, " (?:co|every) (?:(drugi|druga|other) )?($weekday) ")
        val match = found.match ?: return Taken(null, words)
        val every = SentenceSpan(if (match.group(1) != null) 2 else 1, SentenceUnit.WEEK)
        val weekdayPlace = placeOf(weekdays, match.group(2).orEmpty())
        return Taken(FoundRecurrence(RecurrenceKind.FIXED, every, weekday = weekdayPlace, hour = found.hour), found.rest)
    }

    private fun takeRecurringMonthDay(words: List<Word>): Taken<FoundRecurrence?> {
        val pattern = " (?:co|every) (?:($number) )?(miesiac|miesiace|miesiecy|months?) (?:on the )?(\\d{1,2})" +
            "(?: dnia)? (?!(?:$month) )"
        val found = take(words, Regex(pattern))
        val match = found.value
        val dayOfMonth = match?.number(3)
        if (match == null || dayOfMonth == null || dayOfMonth < 1 || dayOfMonth > longestMonth) {
            return Taken(null, words)
        }
        val every = intervalOf(match.group(1), match.group(2).orEmpty())
        return Taken(FoundRecurrence(RecurrenceKind.FIXED, every, dayOfMonth = dayOfMonth), found.rest)
    }

    private fun takeInterval(words: List<Word>): Taken<FoundRecurrence?> {
        val found = take(words, Regex(" (?:co|every) (?:($number) )?($unit)$afterDone "))
        val match = found.value ?: return Taken(null, words)
        val every = intervalOf(match.group(1), match.group(2).orEmpty())
        if (match.group(3) != null || every.unit == SentenceUnit.DAY) {
            return Taken(FoundRecurrence(RecurrenceKind.AFTER_DONE, every), found.rest)
        }
        return Taken(FoundRecurrence(RecurrenceKind.FIXED, every, fixedOnlyWithDay = every.count > 1), found.rest)
    }

    private fun takeDay(words: List<Word>, today: LocalDate): Taken<FoundDay?> {
        for (dayReader in dayReaders) {
            val found = takeWithHour(words, dayReader.pattern)
            val day = found.match?.let { match -> dayReader.day(match, today) }
            if (day != null) {
                return Taken(FoundDay(day, dayReader.byCalendar, found.hour), found.rest)
            }
        }
        return Taken(null, words)
    }

    private fun takeHour(words: List<Word>): Taken<String> {
        val patterns = listOf(
            Regex("(?: (?:o|od|at))? ($hour)[:.]([0-5]\\d)$partOfDay "),
            Regex(" (?:o|at) ($hour)()$partOfDay "),
            Regex(" (1[0-2]|[1-9])() ?(am|pm) "),
        )
        for (pattern in patterns) {
            val found = take(words, pattern)
            val match = found.value
            if (match != null) {
                val time = clockTime(match.group(1).orEmpty(), match.group(2).orEmpty(), match.group(3).orEmpty())
                return Taken(time, found.rest)
            }
        }
        return Taken("", words)
    }

    private fun startOf(repeated: FoundRecurrence?, now: SentenceMoment): LocalDate? {
        if (repeated == null) {
            return null
        }
        if (repeated.weekday != null) {
            return nextWeekday(repeated.weekday, now.day)
        }
        return repeated.dayOfMonth?.let { day -> nextDayOfMonth(day, now.day) } ?: now.day
    }

    private fun dayOfHour(time: String, now: SentenceMoment): LocalDate? {
        if (time.isEmpty()) {
            return null
        }
        return now.day.plusDays(if (time <= now.time) 1 else 0)
    }

    private fun recurrenceOf(repeated: FoundRecurrence?, day: FoundDay?): SentenceRecurrence? {
        if (repeated == null) {
            return null
        }
        val withoutDay = repeated.fixedOnlyWithDay && day?.byCalendar != true
        val kind = if (withoutDay) RecurrenceKind.AFTER_DONE else repeated.kind
        return SentenceRecurrence(kind, repeated.every, repeated.quietAtNight)
    }

    private fun relativeDay(names: String, days: Long): DayReader {
        return DayReader(" (?:(?:na|do|by) )?(?:$names) ", false) { _, today -> today.plusDays(days) }
    }

    private fun takeWithHour(words: List<Word>, pattern: String): TakenWithHour {
        val withHour = take(words, Regex("$pattern($hour) (?!(?:$unit|$month) )"))
        val match = withHour.value
        if (match != null) {
            val time = clockTime(match.group(match.groups.size - 1).orEmpty(), "", "")
            return TakenWithHour(match, time, withHour.rest)
        }
        val plain = take(words, Regex(pattern))
        return TakenWithHour(plain.value, "", plain.rest)
    }

    private fun nextWeekday(weekdayPlace: Int, today: LocalDate): LocalDate {
        val daysSinceMonday = today.dayOfWeek.value - 1
        val ahead = (weekdayPlace - daysSinceMonday + 7) % 7
        return today.plusDays(if (ahead == 0) 7L else ahead.toLong())
    }

    private fun nextDayOfMonth(day: Int, today: LocalDate): LocalDate {
        var shown = YearMonth.from(today)
        var found = existing(shown.year, shown.monthValue, day)
        while (found == null || found.isBefore(today)) {
            shown = shown.plusMonths(1)
            found = existing(shown.year, shown.monthValue, day)
        }
        return found
    }

    private fun writtenDay(written: Triple<Int?, Int?, Int?>, today: LocalDate): LocalDate? {
        val (day, monthNumber, year) = written
        if (day == null || monthNumber == null) {
            return null
        }
        if (year != null && year != 0) {
            return existing(year, monthNumber, day)
        }
        val found = existing(today.year, monthNumber, day)
        return if (found != null && !found.isBefore(today)) found else existing(today.year + 1, monthNumber, day)
    }

    private fun existing(year: Int?, monthNumber: Int?, day: Int?): LocalDate? {
        if (year == null || monthNumber == null || day == null) {
            return null
        }
        return try {
            LocalDate.of(year, monthNumber, day)
        } catch (missing: DateTimeException) {
            null
        }
    }

    private fun plus(day: LocalDate, interval: SentenceSpan): LocalDate {
        val count = interval.count.toLong()
        return when (interval.unit) {
            SentenceUnit.WEEK -> day.plusWeeks(count)
            SentenceUnit.MONTH -> day.plusMonths(count)
            SentenceUnit.YEAR -> day.plusMonths(count * 12)
            else -> day.plusDays(count)
        }
    }

    private fun clockTime(hourText: String, minutes: String, part: String): String {
        val written = hourText.toIntOrNull() ?: 0
        val shifted = if (part in afternoon && written < noon) written + noon else written
        return shifted.toString().padStart(2, '0') + ":" + minutes.ifEmpty { "00" }
    }

    private fun intervalOf(count: String?, unitName: String): SentenceSpan {
        return SentenceSpan(countOf(count), unitIn(units, unitName))
    }

    private fun countOf(written: String?): Int {
        val count = if (written.isNullOrEmpty()) 1 else numbers[written] ?: written.toIntOrNull() ?: 1
        return maxOf(count, 1)
    }

    private fun unitIn(known: List<Pair<SentenceUnit, String>>, name: String): SentenceUnit {
        return known.firstOrNull { (_, names) -> Regex(names).matches(name) }?.first ?: known[0].first
    }

    private fun placeOf(names: List<String>, name: String): Int {
        return names.indexOfFirst { known -> name in known.split('|') }
    }

    private fun onTheDay(): SentenceReminder = SentenceReminder(SentenceSpan(0, SentenceUnit.DAY), null)

    private fun take(words: List<Word>, pattern: Regex): Taken<MatchResult?> {
        val text = " " + words.joinToString(" ") { word -> word.plain } + " "
        val match = pattern.find(text) ?: return Taken(null, words)
        val start = wordsIn(text.substring(0, match.range.first))
        val end = start + wordsIn(match.value)
        return Taken(match, words.filterIndexed { index, _ -> index < start || index >= end })
    }

    private fun wordsIn(text: String): Int = text.split(' ').count { part -> part.isNotEmpty() }

    private fun wordsOf(text: String): List<Word> {
        return text.split(spaces).filter { raw -> raw.isNotEmpty() }.map { raw -> Word(raw, plainOf(raw)) }
    }

    private fun plainOf(raw: String): String {
        val lower = raw.lowercase(Locale.ROOT).replace("ł", "l")
        val plain = Normalizer.normalize(lower, Normalizer.Form.NFD).replace(diacritics, "").replace(edges, "")
        return plain.ifEmpty { "-" }
    }

    private fun titleOf(words: List<Word>): String {
        val title = words.joinToString(" ") { word -> word.raw }.replace(titleEdges, "").take(longestTitle)
        return title.take(1).uppercase() + title.drop(1)
    }

    private fun MatchResult.group(index: Int): String? = groups[index]?.value

    private fun MatchResult.number(index: Int): Int? = group(index)?.toIntOrNull()
}
