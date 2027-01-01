package com.sladamos.scanner.organizer

class PlayedReminderNotifications : ReminderNotifications {

    val shown = mutableListOf<ReminderNotice>()
    val leftOut = mutableListOf<String>()
    val dismissed = mutableSetOf<String>()
    var permitted = true
    var kept = emptyList<NoticeTask>()

    override fun allowed(): Boolean = permitted

    override fun show(reminderNotice: ReminderNotice) {
        shown += reminderNotice
    }

    override fun showing(taskId: String): Boolean {
        val everShown = shown.any { notice -> notice.tasks.any { task -> task.id == taskId } }
        return everShown && taskId !in dismissed && taskId !in leftOut
    }

    override fun leaveOut(taskId: String) {
        leftOut += taskId
    }

    override fun keepOnly(noticeTasks: List<NoticeTask>) {
        kept = noticeTasks
    }
}
