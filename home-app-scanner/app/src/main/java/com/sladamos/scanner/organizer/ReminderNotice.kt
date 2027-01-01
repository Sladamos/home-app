package com.sladamos.scanner.organizer

import java.time.LocalDateTime

/** A notice to show; a round above zero rings an important one again because nobody answered it. */
data class ReminderNotice(
    val kind: NoticeKind,
    val moment: LocalDateTime,
    val tasks: List<NoticeTask>,
    val round: Int = 0,
) {

    val key = when {
        kind != NoticeKind.TASK -> "$kind@${moment.toLocalDate()}"
        round > 0 -> "${tasks.first().id}@$moment!$round"
        else -> "${tasks.first().id}@$moment"
    }

    fun ringsAgain(): Boolean = kind == NoticeKind.TASK && tasks.singleOrNull()?.important == true

    fun only(waitingTasks: List<NoticeTask>): ReminderNotice? {
        val waiting = waitingTasks.map { task -> SeenTask(task.id, task.due.date) to task.due.time }
        val remaining = tasks.filter { task -> SeenTask(task.id, task.due.date) to task.due.time in waiting }
        return if (remaining.isEmpty()) null else copy(tasks = remaining)
    }

    fun without(taskId: String): ReminderNotice? {
        return only(tasks.filter { task -> task.id != taskId })
    }
}
