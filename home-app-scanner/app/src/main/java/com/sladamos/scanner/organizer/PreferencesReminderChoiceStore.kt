package com.sladamos.scanner.organizer

import android.content.Context

class PreferencesReminderChoiceStore(context: Context) : ReminderChoiceStore {

    private val preferences =
        context.applicationContext.getSharedPreferences("organizer-settings", Context.MODE_PRIVATE)
    private val onKey = "remind"
    private val intervalKey = "interval"
    private val soundUriKey = "important-sound-uri"
    private val soundNameKey = "important-sound-name"

    override fun read(): ReminderChoice {
        val savedInterval = preferences.getString(intervalKey, null)
        val checkInterval = CheckInterval.entries.firstOrNull { interval -> interval.name == savedInterval }
        return ReminderChoice(preferences.getBoolean(onKey, false), checkInterval ?: CheckInterval.HOUR, savedSound())
    }

    private fun savedSound(): ImportantSound? {
        val uri = preferences.getString(soundUriKey, null) ?: return null
        return ImportantSound(uri, preferences.getString(soundNameKey, null).orEmpty())
    }

    override fun save(reminderChoice: ReminderChoice) {
        preferences.edit()
            .putBoolean(onKey, reminderChoice.on)
            .putString(intervalKey, reminderChoice.checkInterval.name)
            .putString(soundUriKey, reminderChoice.importantSound?.uri)
            .putString(soundNameKey, reminderChoice.importantSound?.name)
            .apply()
    }
}
