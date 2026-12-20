package com.sladamos.scanner.organizer

import java.time.LocalTime

data class TaskReminder(val start: ReminderStart, val repeat: ReminderRepeat) {

    fun times(due: TaskDue, usualHour: LocalTime): ReminderTimes {
        return ReminderTimes(start.first(due, usualHour), repeat)
    }
}
