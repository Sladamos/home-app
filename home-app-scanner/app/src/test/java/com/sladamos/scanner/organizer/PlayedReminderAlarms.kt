package com.sladamos.scanner.organizer

class PlayedReminderAlarms : ReminderAlarms {

    val waiting = mutableSetOf<String>()

    override fun set(reminderNotice: ReminderNotice) {
        waiting += reminderNotice.key
    }

    override fun cancel(reminderNotice: ReminderNotice) {
        waiting -= reminderNotice.key
    }
}
