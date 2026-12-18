package com.sladamos.scanner.organizer

class InMemoryReminderStore : ReminderStore {

    var planned = emptyList<ReminderNotice>()
    var shown = emptySet<String>()

    override fun readPlanned(): List<ReminderNotice> = planned

    override fun savePlanned(reminderNotices: List<ReminderNotice>) {
        planned = reminderNotices
    }

    override fun readShown(): Set<String> = shown

    override fun saveShown(keys: Set<String>) {
        shown = keys
    }

    override fun together(changes: () -> Unit) {
        changes()
    }
}
