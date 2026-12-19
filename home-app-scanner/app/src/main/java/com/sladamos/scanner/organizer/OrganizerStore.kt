package com.sladamos.scanner.organizer

interface OrganizerStore {

    fun readSentences(): List<WrittenSentence>

    fun changeSentences(newContent: (List<WrittenSentence>) -> List<WrittenSentence>)

    fun readOperations(): List<QueuedOperation>

    fun changeOperations(newContent: (List<QueuedOperation>) -> List<QueuedOperation>)

    fun readDraft(): String

    fun saveDraft(text: String)

    fun readDescriptionDraft(): String

    fun saveDescriptionDraft(description: String)
}
