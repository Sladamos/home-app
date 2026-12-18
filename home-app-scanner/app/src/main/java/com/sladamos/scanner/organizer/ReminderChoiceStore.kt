package com.sladamos.scanner.organizer

interface ReminderChoiceStore {

    fun read(): ReminderChoice

    fun save(reminderChoice: ReminderChoice)
}
