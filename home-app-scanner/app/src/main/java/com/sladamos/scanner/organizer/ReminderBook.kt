package com.sladamos.scanner.organizer

import java.time.LocalDateTime

class ReminderBook(
    private val reminderStore: ReminderStore,
    private val reminderAlarms: ReminderAlarms,
    private val reminderNotifications: ReminderNotifications,
) {

    private val reminderPlanner = ReminderPlanner()

    fun follow(agenda: Agenda, now: LocalDateTime) {
        reminderStore.together { replan(agenda, now) }
    }

    fun ring(key: String) {
        reminderStore.together { showPlanned(key) }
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
        }
    }

    fun forget() {
        reminderStore.together {
            replaceAlarms(emptyList())
            reminderStore.saveShown(emptySet())
            reminderNotifications.keepOnly(emptyList())
        }
    }

    private fun replan(agenda: Agenda, now: LocalDateTime) {
        replaceAlarms(reminderPlanner.coming(agenda, now))
        val waitingTasks = agenda.tasks.mapNotNull { task ->
            task.due?.let { due -> NoticeTask(task.id, task.title, due) }
        }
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

    private fun showPlanned(key: String) {
        if (!reminderNotifications.allowed()) {
            return
        }
        val planned = reminderStore.readPlanned()
        val rung = planned.firstOrNull { notice -> notice.key == key } ?: return
        reminderStore.savePlanned(planned - rung)
        reminderStore.saveShown(reminderStore.readShown() + key)
        reminderNotifications.show(rung)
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
        val tasks = newest.flatMap { notice -> notice.tasks }.distinct()
        val together = newest.singleOrNull() ?: ReminderNotice(NoticeKind.MANY, now, tasks)
        reminderNotifications.show(together)
    }
}
