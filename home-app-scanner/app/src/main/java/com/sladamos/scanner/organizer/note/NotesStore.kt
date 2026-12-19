package com.sladamos.scanner.organizer.note

interface NotesStore {

    fun readKnown(projectUrl: String): List<StickyNote>?

    fun saveKnown(knownNotes: KnownNotes)

    fun forgetKnown()

    fun readChanges(projectUrl: String): List<NoteChange>

    fun addChange(noteChange: NoteChange)

    fun removeChange(noteChange: NoteChange)

    fun readDraft(): NoteDraft?

    fun saveDraft(noteDraft: NoteDraft?)
}
