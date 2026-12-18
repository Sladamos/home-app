package com.sladamos.scanner.organizer

import android.content.Context

class PreferencesReminderStore(
    context: Context,
    private val reminderNoticesText: ReminderNoticesText,
) : ReminderStore {

    private val preferences =
        context.applicationContext.getSharedPreferences("organizer-reminders", Context.MODE_PRIVATE)
    private val plannedKey = "planned"
    private val shownKey = "shown"

    override fun readPlanned(): List<ReminderNotice> {
        return reminderNoticesText.read(preferences.getString(plannedKey, null).orEmpty())
    }

    override fun savePlanned(reminderNotices: List<ReminderNotice>) {
        preferences.edit().putString(plannedKey, reminderNoticesText.textOf(reminderNotices)).apply()
    }

    override fun readShown(): Set<String> = preferences.getStringSet(shownKey, null).orEmpty().toSet()

    override fun saveShown(keys: Set<String>) {
        preferences.edit().putStringSet(shownKey, keys).apply()
    }

    override fun together(changes: () -> Unit) {
        synchronized(preferences) { changes() }
    }
}
