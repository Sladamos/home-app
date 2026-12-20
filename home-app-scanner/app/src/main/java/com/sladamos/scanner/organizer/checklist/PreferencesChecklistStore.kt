package com.sladamos.scanner.organizer.checklist

import android.content.Context

class PreferencesChecklistStore(context: Context) : ChecklistStore {

    private val preferences = context.applicationContext.getSharedPreferences("checklists", Context.MODE_PRIVATE)
    private val checklistsText = ChecklistsText()
    private val knownKey = "known"
    private val changesKey = "changes"

    override fun readKnown(projectUrl: String): List<Checklist> {
        return checklistsText.readKnown(textIn(knownKey))
            ?.takeIf { knownChecklists -> knownChecklists.projectUrl == projectUrl }
            ?.checklists
            .orEmpty()
    }

    override fun saveKnown(knownChecklists: KnownChecklists) {
        preferences.edit().putString(knownKey, checklistsText.textOfKnown(knownChecklists)).apply()
    }

    override fun forgetKnown() {
        preferences.edit().remove(knownKey).apply()
    }

    override fun readChanges(projectUrl: String): List<ChecklistChange> {
        return allChanges().filter { checklistChange -> checklistChange.projectUrl == projectUrl }
    }

    override fun addChange(checklistChange: ChecklistChange) {
        synchronized(preferences) { saveChanges(allChanges() + checklistChange) }
    }

    override fun removeChange(checklistChange: ChecklistChange) {
        synchronized(preferences) { saveChanges(allChanges() - checklistChange) }
    }

    private fun allChanges(): List<ChecklistChange> = checklistsText.readChanges(textIn(changesKey))

    private fun saveChanges(checklistChanges: List<ChecklistChange>) {
        preferences.edit().putString(changesKey, checklistsText.textOfChanges(checklistChanges)).apply()
    }

    private fun textIn(key: String): String = preferences.getString(key, null).orEmpty()
}
