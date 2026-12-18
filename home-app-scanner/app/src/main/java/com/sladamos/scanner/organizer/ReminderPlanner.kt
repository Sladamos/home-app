package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalDateTime

class ReminderPlanner {

    private val plannedDays = 2L
    private val mostAlarms = 100

    fun coming(agenda: Agenda, now: LocalDateTime): List<ReminderNotice> {
        val today = now.toLocalDate()
        return (0..plannedDays)
            .flatMap { days -> noticesOn(agenda, today.plusDays(days)) }
            .filter { notice -> notice.moment.isAfter(now) }
            .sortedBy { notice -> notice.moment }
            .take(mostAlarms)
    }

    fun missed(agenda: Agenda, now: LocalDateTime): List<ReminderNotice> {
        val today = now.toLocalDate()
        val afterUsualHour = !now.toLocalTime().isBefore(agenda.reminderHour)
        val reminders = agenda.tasks
            .mapNotNull { task -> latestNotice(agenda, task, today) }
            .filter { notice -> notice.moment.toLocalDate() == today || afterUsualHour }
        return (reminders + overdueOn(agenda, today)).filter { notice -> !notice.moment.isAfter(now) }
    }

    private fun noticesOn(agenda: Agenda, day: LocalDate): List<ReminderNotice> {
        return agenda.tasks.mapNotNull { task -> noticeOn(agenda, task, day) } + overdueOn(agenda, day)
    }

    private fun noticeOn(agenda: Agenda, task: AgendaTask, day: LocalDate): ReminderNotice? {
        return latestNotice(agenda, task, day)?.takeIf { notice -> notice.moment.toLocalDate() == day }
    }

    private fun latestNotice(agenda: Agenda, task: AgendaTask, day: LocalDate): ReminderNotice? {
        val due = task.due ?: return null
        val moment = task.reminder?.latestMoment(day, due, agenda.reminderHour) ?: return null
        return ReminderNotice(NoticeKind.TASK, moment, listOf(NoticeTask(task.id, task.title, due)))
    }

    private fun overdueOn(agenda: Agenda, day: LocalDate): List<ReminderNotice> {
        val overdue = agenda.tasks
            .filter { task -> task.isOverdue(day) && noticeOn(agenda, task, day) == null }
            .mapNotNull { task -> task.due?.let { due -> NoticeTask(task.id, task.title, due) } }
        if (overdue.isEmpty()) {
            return emptyList()
        }
        return listOf(ReminderNotice(NoticeKind.OVERDUE, day.atTime(agenda.reminderHour), overdue))
    }
}
