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
            resources.getQuantityString(R.plurals.organizer_days_ago, days, days)
        }
    }

    fun recurrence(agendaTask: AgendaTask, taskRecurrence: TaskRecurrence): String {
        val every = every(taskRecurrence.every)
        if (taskRecurrence.kind == RecurrenceKind.AFTER_DONE) {
            return resources.getString(R.string.organizer_after_done, every)
        }
        val day = taskRecurrence.schedule?.day ?: agendaTask.due?.date ?: return every
        return when (taskRecurrence.every.unit) {
            PeriodUnit.DAY -> every
            PeriodUnit.WEEK -> onDay(every, day.format(formatter("EEEE")))
            PeriodUnit.MONTH -> {
                val dayOfMonth = taskRecurrence.schedule?.dayOfMonth ?: day.dayOfMonth
                resources.getString(R.string.organizer_on_month_day, every, dayOfMonth)
            }
            PeriodUnit.YEAR -> onDay(every, day.format(formatter("d MMMM")))
        }
    }

    fun reminder(taskReminder: TaskReminder, due: TaskDue, usualHour: LocalTime): String {
        val before = taskReminder.before
        val first = if (before.count == 0) {
            resources.getString(R.string.organizer_reminder_on_the_day, time(due.time ?: usualHour))
        } else {
            resources.getString(R.string.organizer_reminder_before, count(before), time(usualHour))
        }
        val days = taskReminder.repeatEveryDays ?: return first
        val repeated = every(TaskInterval(days, PeriodUnit.DAY))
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

    private fun every(taskInterval: TaskInterval): String {
        val plural = when (taskInterval.unit) {
            PeriodUnit.DAY -> R.plurals.organizer_every_days
            PeriodUnit.WEEK -> R.plurals.organizer_every_weeks
            PeriodUnit.MONTH -> R.plurals.organizer_every_months
            PeriodUnit.YEAR -> R.plurals.organizer_every_years
        }
        return resources.getQuantityString(plural, taskInterval.count, taskInterval.count)
    }

    private fun count(taskInterval: TaskInterval): String {
        val plural = when (taskInterval.unit) {
            PeriodUnit.DAY -> R.plurals.organizer_count_days
            PeriodUnit.WEEK -> R.plurals.organizer_count_weeks
            PeriodUnit.MONTH -> R.plurals.organizer_count_months
            PeriodUnit.YEAR -> R.plurals.organizer_count_years
        }
        return resources.getQuantityString(plural, taskInterval.count, taskInterval.count)
    }

    private fun onDay(every: String, day: String): String {
        return resources.getString(R.string.organizer_on_weekday, every, day)
    }

    private fun withTime(day: String, time: LocalTime?): String {
        return if (time == null) day else resources.getString(R.string.organizer_day_and_time, day, time(time))
    }

    private fun yearOf(date: LocalDate): String = if (date.year == today.year) "" else " yyyy"

    private fun formatter(pattern: String): DateTimeFormatter = DateTimeFormatter.ofPattern(pattern, locale)
}
