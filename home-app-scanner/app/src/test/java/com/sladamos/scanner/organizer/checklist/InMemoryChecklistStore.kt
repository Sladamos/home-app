package com.sladamos.scanner.organizer.checklist

class InMemoryChecklistStore : ChecklistStore {

    var known: KnownChecklists? = null
    var changes = emptyList<ChecklistChange>()

    override fun readKnown(projectUrl: String): List<Checklist> {
        return known?.takeIf { knownChecklists -> knownChecklists.projectUrl == projectUrl }?.checklists.orEmpty()
    }

    override fun saveKnown(knownChecklists: KnownChecklists) {
        known = knownChecklists
    }

    override fun forgetKnown() {
        known = null
    }

    override fun readChanges(projectUrl: String): List<ChecklistChange> {
        return changes.filter { checklistChange -> checklistChange.projectUrl == projectUrl }
    }

    override fun addChange(checklistChange: ChecklistChange) {
        changes = changes + checklistChange
    }

    override fun removeChange(checklistChange: ChecklistChange) {
        changes = changes - checklistChange
    }
}
