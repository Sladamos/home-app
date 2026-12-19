package com.sladamos.scanner.organizer

class InMemoryOrganizerStore : OrganizerStore {

    var sentences = emptyList<WrittenSentence>()
    var operations = emptyList<QueuedOperation>()
    var draft = ""
    var descriptionDraft = ""

    override fun readSentences(): List<WrittenSentence> = sentences

    override fun changeSentences(newContent: (List<WrittenSentence>) -> List<WrittenSentence>) {
        sentences = newContent(sentences)
    }

    override fun readOperations(): List<QueuedOperation> = operations

    override fun changeOperations(newContent: (List<QueuedOperation>) -> List<QueuedOperation>) {
        operations = newContent(operations)
    }

    override fun readDraft(): String = draft

    override fun saveDraft(text: String) {
        draft = text
    }

    override fun readDescriptionDraft(): String = descriptionDraft

    override fun saveDescriptionDraft(description: String) {
        descriptionDraft = description
    }
}
