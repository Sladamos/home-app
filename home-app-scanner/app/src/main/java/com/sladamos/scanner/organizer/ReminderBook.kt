package com.sladamos.scanner.organizer

import java.time.Duration
import java.time.LocalDateTime

class ReminderBook(
    private val reminderStore: ReminderStore,
    private val reminderAlarms: ReminderAlarms,
    reminderSignals: ReminderSignals,
) {

    private val reminderNotifications = reminderSignals.reminderNotifications
    private val importantRinging = reminderSignals.importantRinging

    private val reminderPlanner = ReminderPlanner()
    private val ringAgainAfter = Duration.ofMinutes(5)
    private val mostRingsAgain = 3

    fun follow(agenda: Agenda, now: LocalDateTime) {
        reminderStore.together { replan(agenda, now) }
    }

    fun ring(key: String, now: LocalDateTime) {
        reminderStore.together { showPlanned(key, now) }
    }

    fun setAgain() {
        reminderStore.together {
            reminderStore.readPlanned().forEach { notice -> reminderAlarms.set(notice) }
        }
    }

    fun answered(taskId: String) {
        reminderStore.together {
            replaceAlarms(reminderStore.readPlanned().mapNotNull { notice -> notice.without(taskId) })
            reminderNotifications.leaveOut(taskId)
            importantRinging.stop()
        }
    }

    fun forget() {
        reminderStore.together {
            replaceAlarms(emptyList())
            importantRinging.stop()
            reminderStore.saveShown(emptySet())
            reminderNotifications.keepOnly(emptyList())
        }
    }

    private fun replan(agenda: Agenda, now: LocalDateTime) {
        val waitingTasks = agenda.tasks.mapNotNull { task ->
            task.due?.let { due -> NoticeTask(task.id, task.title, due) }
        }
        val ringingAgain = reminderStore.readPlanned()
            .filter { notice -> notice.round > 0 && notice.only(waitingTasks) != null }
        replaceAlarms(reminderPlanner.coming(agenda, now) + ringingAgain)
        reminderNotifications.keepOnly(waitingTasks)
        if (!reminderNotifications.allowed()) {
            return
        }
        val missed = reminderPlanner.missed(agenda, now)
        val shown = reminderStore.readShown()
        val alreadyShown = reminderPlanner.passed(agenda, now).filter { notice -> notice.key in shown }
        reminderStore.saveShown((alreadyShown + missed).map { notice -> notice.key }.toSet())
        showTogether(missed.filter { notice -> notice.key !in shown }, now)
    }

    private fun showPlanned(key: String, now: LocalDateTime) {
        if (!reminderNotifications.allowed()) {
            return
        }
        val planned = reminderStore.readPlanned()
        val rung = planned.firstOrNull { notice -> notice.key == key } ?: return
        reminderStore.savePlanned(planned - rung)
        reminderStore.saveShown(reminderStore.readShown() + key)
        val answered = rung.round > 0 && !reminderNotifications.showing(rung.tasks.first().id)
        if (!answered) {
            show(rung, now)
        }
    }

    private fun show(reminderNotice: ReminderNotice, now: LocalDateTime) {
        reminderNotifications.show(reminderNotice)
        if (!reminderNotice.ringsAgain()) {
            return
        }
        importantRinging.ring(reminderNotice.tasks.first())
        if (reminderNotice.round >= mostRingsAgain) {
            return
        }
        val again = reminderNotice.copy(moment = now.plus(ringAgainAfter), round = reminderNotice.round + 1)
        reminderStore.savePlanned(reminderStore.readPlanned() + again)
        reminderAlarms.set(again)
    }

    private fun replaceAlarms(coming: List<ReminderNotice>) {
        reminderStore.readPlanned().forEach { notice -> reminderAlarms.cancel(notice) }
        reminderStore.savePlanned(coming)
        coming.forEach { notice -> reminderAlarms.set(notice) }
    }

    private fun showTogether(unseen: List<ReminderNotice>, now: LocalDateTime) {
        if (unseen.isEmpty()) {
            return
        }
        val newest = unseen.associateBy { notice -> notice.tasks }.values
        val (important, ordinary) = newest.partition { notice -> notice.ringsAgain() }
        important.distinctBy { notice -> notice.tasks }.forEach { notice -> show(notice, now) }
        val importantTasks = important.flatMap { notice -> notice.tasks }.map { task -> task.id }.toSet()
        val tasks = ordinary.flatMap { notice -> notice.tasks }.filter { task -> task.id !in importantTasks }.distinct()
        if (tasks.isEmpty()) {
            return
        }
        val together = ordinary.singleOrNull() ?: ReminderNotice(NoticeKind.MANY, now, tasks)
        show(together, now)
    }
}
