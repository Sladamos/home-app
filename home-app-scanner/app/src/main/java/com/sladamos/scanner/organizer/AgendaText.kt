package com.sladamos.scanner.organizer

import android.content.res.Resources
import com.sladamos.scanner.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class AgendaText(private val resources: Resources, private val today: LocalDate) {

    private val locale = resources.configuration.locales[0]

    fun capital(text: String): String = text.replaceFirstChar { letter -> letter.titlecase(locale) }

    fun heading(date: LocalDate): String {
        val named = when (date) {
            today -> resources.getString(R.string.organizer_today)
            today.plusDays(1) -> resources.getString(R.string.organizer_tomorrow)
            else -> fullDay(date)
        }
        return capital(named)
    }

    fun fullDay(date: LocalDate): String = date.format(formatter("EEEE, d MMMM${yearOf(date)}"))

    fun time(time: LocalTime): String = time.format(formatter("H:mm"))

    fun due(due: TaskDue): String = withTime(fullDay(due.date), due.time)

    fun daysAgo(date: LocalDate): String {
        val days = ChronoUnit.DAYS.between(date, today).toInt()
        return if (days <= 0) {
            resources.getString(R.string.organizer_today)
        } else {
            quantity(R.plurals.organizer_days_ago, days)
        }
    }

    fun recurrence(agendaTask: AgendaTask, taskRecurrence: TaskRecurrence): String {
        val every = every(taskRecurrence.every)
        if (taskRecurrence.kind == RecurrenceKind.AFTER_DONE) {
            return resources.getString(R.string.organizer_after_done, every)
        }
        val day = taskRecurrence.schedule?.day ?: agendaTask.due?.date ?: return every
        return when (taskRecurrence.every.unit) {
            PeriodUnit.HOUR, PeriodUnit.DAY -> every
            PeriodUnit.WEEK -> onDay(every, day.format(formatter("EEEE")))
            PeriodUnit.MONTH -> {
                val dayOfMonth = taskRecurrence.schedule?.dayOfMonth ?: day.dayOfMonth
                resources.getString(R.string.organizer_on_month_day, every, dayOfMonth)
            }
            PeriodUnit.YEAR -> onDay(every, day.format(formatter("d MMMM")))
        }
    }

    fun reminder(taskReminder: TaskReminder, due: TaskDue, usualHour: LocalTime): String {
        val start = taskReminder.start
        val hour = time(start.first(due, usualHour).toLocalTime())
        val minutes = if (due.time == null) null else start.minutesBefore
        val before = minutes?.let { count -> count(ClockSpan(count)) }
            ?: if (start.before.count == 0) null else count(start.before)
        val first = if (before == null) {
            resources.getString(R.string.organizer_reminder_on_the_day, hour)
        } else {
            resources.getString(R.string.organizer_reminder_before, before, hour)
        }
        val repeated = every(taskReminder.repeat) ?: return first
        return resources.getString(R.string.organizer_reminder_repeated, first, repeated)
    }

    fun notice(due: TaskDue): String {
        if (due.date.isBefore(today)) {
            val day = due.date.format(formatter("d MMMM${yearOf(due.date)}"))
            return resources.getString(R.string.organizer_notice_late, day)
        }
        val named = heading(due.date).replaceFirstChar { letter -> letter.lowercase(locale) }
        return withTime(if (due.date.isAfter(today.plusDays(1))) fullDay(due.date) else named, due.time)
    }

    private fun every(reminderRepeat: ReminderRepeat): String? {
        return reminderRepeat.everyMinutes?.let { minutes -> every(ClockSpan(minutes)) }
            ?: reminderRepeat.everyDays?.let { days -> every(TaskInterval(days, PeriodUnit.DAY)) }
    }

    private fun every(clockSpan: ClockSpan): String {
        val hours = clockSpan.wholeHours ?: return quantity(R.plurals.organizer_every_minutes, clockSpan.minutes)
        return quantity(R.plurals.organizer_every_hours, hours)
    }

    private fun count(clockSpan: ClockSpan): String {
        val hours = clockSpan.wholeHours ?: return quantity(R.plurals.organizer_count_minutes, clockSpan.minutes)
        return quantity(R.plurals.organizer_count_hours, hours)
    }

    private fun quantity(plural: Int, count: Int): String = resources.getQuantityString(plural, count, count)

    private fun every(taskInterval: TaskInterval): String {
        val plural = when (taskInterval.unit) {
            PeriodUnit.HOUR -> R.plurals.organizer_every_hours
            PeriodUnit.DAY -> R.plurals.organizer_every_days
            PeriodUnit.WEEK -> R.plurals.organizer_every_weeks
            PeriodUnit.MONTH -> R.plurals.organizer_every_months
            PeriodUnit.YEAR -> R.plurals.organizer_every_years
        }
        return quantity(plural, taskInterval.count)
    }

    private fun count(taskInterval: TaskInterval): String {
        val plural = when (taskInterval.unit) {
            PeriodUnit.HOUR -> R.plurals.organizer_count_hours
            PeriodUnit.DAY -> R.plurals.organizer_count_days
            PeriodUnit.WEEK -> R.plurals.organizer_count_weeks
            PeriodUnit.MONTH -> R.plurals.organizer_count_months
            PeriodUnit.YEAR -> R.plurals.organizer_count_years
        }
        return quantity(plural, taskInterval.count)
    }

    private fun onDay(every: String, day: String): String {
        return resources.getString(R.string.organizer_on_weekday, every, day)
    }

    fun dayWithTime(date: LocalDate, time: LocalTime?): String = withTime(fullDay(date), time)

    private fun withTime(day: String, time: LocalTime?): String {
        return if (time == null) day else resources.getString(R.string.organizer_day_and_time, day, time(time))
    }

    private fun yearOf(date: LocalDate): String = if (date.year == today.year) "" else " yyyy"

    private fun formatter(pattern: String): DateTimeFormatter = DateTimeFormatter.ofPattern(pattern, locale)
}
