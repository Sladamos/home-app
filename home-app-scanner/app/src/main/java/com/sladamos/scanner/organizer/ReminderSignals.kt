package com.sladamos.scanner.organizer

/** How a reminder reaches the owner: the notification, and for an important one the alarm sound. */
class ReminderSignals(
    val reminderNotifications: ReminderNotifications,
    val importantRinging: ImportantRinging,
)
