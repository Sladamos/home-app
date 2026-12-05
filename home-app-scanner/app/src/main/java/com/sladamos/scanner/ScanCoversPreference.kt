package com.sladamos.scanner

import android.content.Context

class ScanCoversPreference(context: Context) {

    private val preferences = context.getSharedPreferences("scanner", Context.MODE_PRIVATE)
    private val key = "scan-covers"

    fun isOn(): Boolean {
        return preferences.getBoolean(key, false)
    }

    fun save(on: Boolean) {
        preferences.edit().putBoolean(key, on).apply()
    }
}
