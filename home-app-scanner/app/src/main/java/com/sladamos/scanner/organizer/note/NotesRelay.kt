package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer

interface NotesRelay {

    fun stickyNotes(phoneConnection: PhoneConnection): NotesAnswer

    fun send(phoneConnection: PhoneConnection, noteChange: NoteChange): OrganizerAnswer
}
