package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalDateTime

class ReminderPlanner {

    private val plannedDays = 2L
    private val mostAlarms = 400
    private val mostAlarmsOfTask = 75

    fun coming(agenda: Agenda, now: LocalDateTime): List<ReminderNotice> {
        val today = now.toLocalDate()
        val days = (0..plannedDays).map { count -> today.plusDays(count) }
        val reminders = agenda.tasks.flatMap { task ->
            days.flatMap { day -> noticesOn(agenda, task, day) }
                .filter { notice -> notice.moment.isAfter(now) }
                .take(mostAlarmsOfTask)
        }
        val overdue = days.flatMap { day -> overdueOn(agenda, day) }.filter { notice -> notice.moment.isAfter(now) }
        return (reminders + overdue).sortedBy { notice -> notice.moment }.take(mostAlarms)
    }

    fun missed(agenda: Agenda, now: LocalDateTime): List<ReminderNotice> {
        val afterUsualHour = !now.toLocalTime().isBefore(agenda.reminderHour)
        return passed(agenda, now)
            .filter { notice -> notice.moment.toLocalDate() == now.toLocalDate() || afterUsualHour }
    }

    fun passed(agenda: Agenda, now: LocalDateTime): List<ReminderNotice> {
        val reminders = agenda.tasks.flatMap { task ->
            val due = task.due ?: return@flatMap emptyList()
            val moments = task.reminder?.times(due, agenda.reminderHour)?.missedUntil(now, agenda.quietHours)
            moments.orEmpty().map { moment -> noticeOf(task, due, moment) }
        }
        val overdue = overdueOn(agenda, now.toLocalDate()).filter { notice -> !notice.moment.isAfter(now) }
        return reminders + overdue
    }

    private fun noticesOn(agenda: Agenda, task: AgendaTask, day: LocalDate): List<ReminderNotice> {
        val due = task.due ?: return emptyList()
        val moments = task.reminder?.times(due, agenda.reminderHour)?.on(day, agenda.quietHours)
        return moments.orEmpty().map { moment -> noticeOf(task, due, moment) }
    }

    private fun noticeOf(task: AgendaTask, due: TaskDue, moment: LocalDateTime): ReminderNotice {
        val important = task.reminder?.important == true
        return ReminderNotice(NoticeKind.TASK, moment, listOf(NoticeTask(task.id, task.title, due, important)))
    }

    private fun overdueOn(agenda: Agenda, day: LocalDate): List<ReminderNotice> {
        val moment = day.atTime(agenda.reminderHour)
        val (important, ordinary) = agenda.tasks
            .filter { task -> task.isOverdue(day) && noticesOn(agenda, task, day).isEmpty() }
            .partition { task -> task.reminder?.important == true }
        val alone = important.mapNotNull { task -> task.due?.let { due -> noticeOf(task, due, moment) } }
        val overdue = ordinary.mapNotNull { task -> task.due?.let { due -> NoticeTask(task.id, task.title, due) } }
        if (overdue.isEmpty()) {
            return alone
        }
        return alone + ReminderNotice(NoticeKind.OVERDUE, moment, overdue)
    }
}
