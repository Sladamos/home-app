package com.sladamos.scanner.organizer

import android.content.Context

class PreferencesOrganizerStore(
    context: Context,
    private val writtenSentencesText: WrittenSentencesText,
    private val queuedOperationsText: QueuedOperationsText,
) : OrganizerStore {

    private val preferences = context.applicationContext.getSharedPreferences("organizer", Context.MODE_PRIVATE)
    private val sentencesKey = "sentences"
    private val operationsKey = "operations"
    private val draftKey = "draft"

    override fun readSentences(): List<WrittenSentence> {
        return writtenSentencesText.read(preferences.getString(sentencesKey, null).orEmpty())
    }

    override fun changeSentences(newContent: (List<WrittenSentence>) -> List<WrittenSentence>) {
        synchronized(preferences) {
            val changed = newContent(readSentences())
            preferences.edit().putString(sentencesKey, writtenSentencesText.textOf(changed)).apply()
        }
    }

    override fun readOperations(): List<QueuedOperation> {
        return queuedOperationsText.read(preferences.getString(operationsKey, null).orEmpty())
    }

    override fun changeOperations(newContent: (List<QueuedOperation>) -> List<QueuedOperation>) {
        synchronized(preferences) {
            val changed = newContent(readOperations())
            preferences.edit().putString(operationsKey, queuedOperationsText.textOf(changed)).apply()
        }
    }

    override fun readDraft(): String = preferences.getString(draftKey, null).orEmpty()

    override fun saveDraft(text: String) {
        preferences.edit().putString(draftKey, text).apply()
    }
}
