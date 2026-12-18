package com.sladamos.scanner.organizer

interface ReminderAlarms {

    fun set(reminderNotice: ReminderNotice)

    fun cancel(reminderNotice: ReminderNotice)
}
