package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.AgendaStatus
import com.sladamos.scanner.organizer.OrganizerAnswer

class PlayedNotesRelay : NotesRelay {

    var status = AgendaStatus.RECEIVED
    var stickyNotes = emptyList<StickyNote>()
    var answerTo: (NoteChange) -> OrganizerAnswer = { OrganizerAnswer.SAVED }
    val sent = mutableListOf<NoteChange>()

    override fun stickyNotes(phoneConnection: PhoneConnection): NotesAnswer {
        return NotesAnswer(status, if (status == AgendaStatus.RECEIVED) stickyNotes else emptyList())
    }

    override fun send(phoneConnection: PhoneConnection, noteChange: NoteChange): OrganizerAnswer {
        sent += noteChange
        return answerTo(noteChange)
    }

    fun goOffline() {
        status = AgendaStatus.NOT_RECEIVED
        answerTo = { OrganizerAnswer.NOT_DELIVERED }
    }
}
