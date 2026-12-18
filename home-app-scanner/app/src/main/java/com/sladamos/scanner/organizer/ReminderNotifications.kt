package com.sladamos.scanner.organizer

interface ReminderNotifications {

    fun allowed(): Boolean

    fun show(reminderNotice: ReminderNotice)

    fun leaveOut(taskId: String)

    fun keepOnly(noticeTasks: List<NoticeTask>)
}
