package com.sladamos.scanner.organizer

interface ReminderNotifications {

    fun allowed(): Boolean

    fun show(reminderNotice: ReminderNotice)

    fun showing(taskId: String): Boolean

    fun leaveOut(taskId: String)

    fun keepOnly(noticeTasks: List<NoticeTask>)
}
