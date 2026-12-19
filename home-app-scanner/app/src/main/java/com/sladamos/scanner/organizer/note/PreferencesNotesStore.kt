package com.sladamos.scanner.organizer.note

import android.content.Context

class PreferencesNotesStore(context: Context, private val notesText: NotesText) : NotesStore {

    private val preferences = context.applicationContext.getSharedPreferences("notes", Context.MODE_PRIVATE)
    private val knownKey = "known"
    private val changesKey = "changes"
    private val draftKey = "draft"

    override fun readKnown(projectUrl: String): List<StickyNote>? {
        return notesText.readKnown(textIn(knownKey))
            ?.takeIf { knownNotes -> knownNotes.projectUrl == projectUrl }
            ?.stickyNotes
    }

    override fun saveKnown(knownNotes: KnownNotes) {
        preferences.edit().putString(knownKey, notesText.textOfKnown(knownNotes)).apply()
    }

    override fun forgetKnown() {
        preferences.edit().remove(knownKey).apply()
    }

    override fun readChanges(projectUrl: String): List<NoteChange> {
        return allChanges().filter { noteChange -> noteChange.projectUrl == projectUrl }
    }

    override fun addChange(noteChange: NoteChange) {
        synchronized(preferences) { saveChanges(allChanges() + noteChange) }
    }

    override fun removeChange(noteChange: NoteChange) {
        synchronized(preferences) { saveChanges(allChanges() - noteChange) }
    }

    override fun readDraft(): NoteDraft? = notesText.readDraft(textIn(draftKey))

    override fun saveDraft(noteDraft: NoteDraft?) {
        val text = noteDraft?.let { draft -> notesText.textOfDraft(draft) }
        preferences.edit().putString(draftKey, text).apply()
    }

    private fun allChanges(): List<NoteChange> = notesText.readChanges(textIn(changesKey))

    private fun saveChanges(noteChanges: List<NoteChange>) {
        preferences.edit().putString(changesKey, notesText.textOfChanges(noteChanges)).apply()
    }

    private fun textIn(key: String): String = preferences.getString(key, null).orEmpty()
}
