package com.sladamos.scanner.organizer

import java.time.LocalDateTime

data class ReminderNotice(val kind: NoticeKind, val moment: LocalDateTime, val tasks: List<NoticeTask>) {

    val key = if (kind == NoticeKind.TASK) "${tasks.first().id}@$moment" else "$kind@${moment.toLocalDate()}"

    fun only(waitingTasks: List<NoticeTask>): ReminderNotice? {
        val waiting = waitingTasks.map { task -> SeenTask(task.id, task.due.date) to task.due.time }
        val remaining = tasks.filter { task -> SeenTask(task.id, task.due.date) to task.due.time in waiting }
        return if (remaining.isEmpty()) null else copy(tasks = remaining)
    }

    fun without(taskId: String): ReminderNotice? {
        return only(tasks.filter { task -> task.id != taskId })
    }
}
