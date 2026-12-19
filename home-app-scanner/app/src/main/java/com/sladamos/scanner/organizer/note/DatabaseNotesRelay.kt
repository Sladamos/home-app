package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer
import com.sladamos.scanner.organizer.OrganizerReplyReader
import com.sladamos.scanner.organizer.PhoneFunctions
import com.sladamos.scanner.organizer.TaskOperation

class DatabaseNotesRelay(
    private val phoneFunctions: PhoneFunctions,
    private val notesReader: NotesReader,
    private val organizerReplyReader: OrganizerReplyReader,
) : NotesRelay {

    override fun stickyNotes(phoneConnection: PhoneConnection): NotesAnswer {
        val reading = TaskOperation("organizer_sticky_notes", emptyMap())
        val databaseReply = phoneFunctions.replyOf(phoneConnection, reading)
        return notesReader.answerOf(databaseReply)
    }

    override fun send(phoneConnection: PhoneConnection, noteChange: NoteChange): OrganizerAnswer {
        val databaseReply = phoneFunctions.replyOf(phoneConnection, operationOf(noteChange))
        return organizerReplyReader.answerOf(databaseReply)
    }

    private fun operationOf(noteChange: NoteChange): TaskOperation {
        val stickyNote = noteChange.stickyNote
        val noteId = "note_id" to stickyNote.id
        val day = noteChange.changedOn.toString()
        return when (noteChange.kind) {
            NoteChangeKind.WRITTEN -> TaskOperation(
                "put_phone_sticky_note",
                mapOf(
                    noteId,
                    "note_text" to stickyNote.text,
                    "note_colour" to stickyNote.colour.name,
                    "seen_text" to noteChange.seenText,
                    "written_on" to day,
                ),
            )
            NoteChangeKind.SETTLED -> TaskOperation("settle_phone_sticky_note", mapOf(noteId, "settled_on" to day))
            NoteChangeKind.RESTORED -> TaskOperation("restore_phone_sticky_note", mapOf(noteId))
        }
    }
}
