package com.sladamos.scanner.organizer.note

class InMemoryNotesStore : NotesStore {

    var known: KnownNotes? = null
    var changes = emptyList<NoteChange>()
    var draft: NoteDraft? = null

    override fun readKnown(projectUrl: String): List<StickyNote>? {
        return known?.takeIf { knownNotes -> knownNotes.projectUrl == projectUrl }?.stickyNotes
    }

    override fun saveKnown(knownNotes: KnownNotes) {
        known = knownNotes
    }

    override fun forgetKnown() {
        known = null
    }

    override fun readChanges(projectUrl: String): List<NoteChange> {
        return changes.filter { noteChange -> noteChange.projectUrl == projectUrl }
    }

    override fun addChange(noteChange: NoteChange) {
        changes = changes + noteChange
    }

    override fun removeChange(noteChange: NoteChange) {
        changes = changes - noteChange
    }

    override fun readDraft(): NoteDraft? = draft

    override fun saveDraft(noteDraft: NoteDraft?) {
        draft = noteDraft
    }
}
