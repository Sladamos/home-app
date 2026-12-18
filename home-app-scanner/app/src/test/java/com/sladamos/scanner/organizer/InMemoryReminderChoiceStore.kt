package com.sladamos.scanner.organizer

class InMemoryReminderChoiceStore(var reminderChoice: ReminderChoice) : ReminderChoiceStore {

    override fun read(): ReminderChoice = reminderChoice

    override fun save(reminderChoice: ReminderChoice) {
        this.reminderChoice = reminderChoice
    }
}
