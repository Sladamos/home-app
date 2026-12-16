package com.sladamos.scanner.tocheck

import android.content.Context

class ToCheckReminderPreference(context: Context) {

    private val preferences = context.getSharedPreferences("to-check", Context.MODE_PRIVATE)
    private val key = "remind"

    fun isOn(): Boolean {
        return preferences.getBoolean(key, true)
    }

    fun save(on: Boolean) {
        preferences.edit().putBoolean(key, on).apply()
    }
}
