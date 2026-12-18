package com.sladamos.scanner

import android.content.Context

class PreferencesHiddenModuleStore(context: Context) : HiddenModuleStore {

    private val preferences = context.getSharedPreferences("modules", Context.MODE_PRIVATE)
    private val hiddenKey = "hidden"
    private val knownKey = "known"
    private val knownBeforeOrganizer = setOf(AppModule.BOOKS.name, AppModule.FINANCE.name)

    override fun read(): SavedModules? {
        val hidden = preferences.getStringSet(hiddenKey, null) ?: return null
        val known = preferences.getStringSet(knownKey, null) ?: knownBeforeOrganizer
        return SavedModules(hidden.toSet(), known.toSet())
    }

    override fun save(savedModules: SavedModules) {
        preferences.edit()
            .putStringSet(hiddenKey, savedModules.hidden)
            .putStringSet(knownKey, savedModules.known)
            .apply()
    }
}
