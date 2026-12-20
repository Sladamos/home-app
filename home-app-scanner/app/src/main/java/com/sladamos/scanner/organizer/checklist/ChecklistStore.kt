package com.sladamos.scanner.organizer.checklist

interface ChecklistStore {

    fun readKnown(projectUrl: String): List<Checklist>

    fun saveKnown(knownChecklists: KnownChecklists)

    fun forgetKnown()

    fun readChanges(projectUrl: String): List<ChecklistChange>

    fun addChange(checklistChange: ChecklistChange)

    fun removeChange(checklistChange: ChecklistChange)
}
