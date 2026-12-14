package com.sladamos.scanner

import android.content.Context

class PreferencesHiddenModuleStore(context: Context) : HiddenModuleStore {

    private val preferences = context.getSharedPreferences("modules", Context.MODE_PRIVATE)
    private val key = "hidden"

    override fun read(): Set<String> = preferences.getStringSet(key, null).orEmpty().toSet()

    override fun save(hiddenModules: Set<String>) {
        preferences.edit().putStringSet(key, hiddenModules).apply()
    }
}
