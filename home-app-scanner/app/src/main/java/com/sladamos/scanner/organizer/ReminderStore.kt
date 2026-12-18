package com.sladamos.scanner.organizer

interface ReminderStore {

    fun readPlanned(): List<ReminderNotice>

    fun savePlanned(reminderNotices: List<ReminderNotice>)

    fun readShown(): Set<String>

    fun saveShown(keys: Set<String>)

    fun together(changes: () -> Unit)
}
