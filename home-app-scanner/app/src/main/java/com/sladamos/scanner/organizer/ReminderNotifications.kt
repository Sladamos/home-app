package com.sladamos.scanner.organizer

interface ReminderNotifications {

    fun show(reminderNotice: ReminderNotice)

    fun leaveOut(taskId: String)

    fun keepOnly(noticeTasks: List<NoticeTask>)
}
