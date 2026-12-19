package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer

class NoteDelivery(private val notesStore: NotesStore, private val notesRelay: NotesRelay) {

    private val answersWorthRepeating =
        setOf(OrganizerAnswer.NOT_DELIVERED, OrganizerAnswer.OLD_ORGANIZER, OrganizerAnswer.DISCONNECTED)
    private val refusals = setOf(OrganizerAnswer.TOO_MANY, OrganizerAnswer.WRONG_NOTE)

    fun deliverWaiting(phoneConnection: PhoneConnection): OrganizerAnswer {
        return synchronized(DeliveryTurn) { deliver(phoneConnection) }
    }

    private fun deliver(phoneConnection: PhoneConnection): OrganizerAnswer {
        val refused = mutableMapOf<String, OrganizerAnswer>()
        for (noteChange in notesStore.readChanges(phoneConnection.projectUrl)) {
            val noteId = noteChange.stickyNote.id
            if (noteId in refused) {
                continue
            }
            val organizerAnswer = notesRelay.send(phoneConnection, noteChange)
            when (organizerAnswer) {
                in answersWorthRepeating -> return organizerAnswer
                in refusals -> refused[noteId] = organizerAnswer
                else -> notesStore.removeChange(noteChange)
            }
        }
        return refused.values.firstOrNull() ?: OrganizerAnswer.SAVED
    }
}
