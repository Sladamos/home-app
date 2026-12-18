package com.sladamos.scanner.organizer

import android.content.Context

class PreferencesReminderChoiceStore(context: Context) : ReminderChoiceStore {

    private val preferences =
        context.applicationContext.getSharedPreferences("organizer-settings", Context.MODE_PRIVATE)
    private val onKey = "remind"
    private val intervalKey = "interval"

    override fun read(): ReminderChoice {
        val savedInterval = preferences.getString(intervalKey, null)
        val checkInterval = CheckInterval.entries.firstOrNull { interval -> interval.name == savedInterval }
        return ReminderChoice(preferences.getBoolean(onKey, false), checkInterval ?: CheckInterval.HOUR)
    }

    override fun save(reminderChoice: ReminderChoice) {
        preferences.edit()
            .putBoolean(onKey, reminderChoice.on)
            .putString(intervalKey, reminderChoice.checkInterval.name)
            .apply()
    }
}
