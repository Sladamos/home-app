package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.organizer.AgendaStatus
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class NotesTextTest {

    private val url = "https://abc.supabase.co"
    private val notesText = NotesText()
    private val notesReader = NotesReader(notesText)
    private val stickyNote = StickyNote("n1", "Filmy:\n– \"Diuna 2\"", NoteColour.GREEN)
    private val unreadable = listOf("", "{", "[{}]", "[1]", "{}")

    @Test
    fun readsBackKnownNotes() {
        val knownNotes = KnownNotes(url, listOf(stickyNote))

        assertThat(notesText.readKnown(notesText.textOfKnown(knownNotes))).isEqualTo(knownNotes)
        assertThat(unreadable.mapNotNull { text -> notesText.readKnown(text) }).isEmpty()
    }

    @Test
    fun readsBackChanges() {
        val day = LocalDate.of(2026, 12, 19)
        val noteChanges = listOf(
            NoteChange(url, NoteChangeKind.WRITTEN, stickyNote, "Filmy", day),
            NoteChange(url, NoteChangeKind.SETTLED, stickyNote, null, day),
        )

        assertThat(notesText.readChanges(notesText.textOfChanges(noteChanges))).isEqualTo(noteChanges)
        assertThat(unreadable.flatMap { text -> notesText.readChanges(text) }).isEmpty()
    }

    @Test
    fun readsBackANoteBeingWritten() {
        val drafts = listOf(
            NoteDraft(null, "", NoteColour.PINK),
            NoteDraft(stickyNote, "Filmy ", NoteColour.BLUE),
        )

        assertThat(drafts.map { draft -> notesText.readDraft(notesText.textOfDraft(draft)) }).isEqualTo(drafts)
        assertThat(unreadable.mapNotNull { text -> notesText.readDraft(text) }).isEmpty()
    }

    @Test
    fun readsNotesFromTheComputer() {
        val body = """{"status":"connected","notes":[{"id":"n1","text":"Wiertarka","colour":"PINK"}]}"""

        assertThat(notesReader.answerOf(DatabaseReply(200, body)))
            .isEqualTo(NotesAnswer(AgendaStatus.RECEIVED, listOf(StickyNote("n1", "Wiertarka", NoteColour.PINK))))
    }

    @Test
    fun tellsWhyThereAreNoNotes() {
        val replies = listOf(
            null,
            DatabaseReply(404, ""),
            DatabaseReply(500, ""),
            DatabaseReply(200, "{"),
            DatabaseReply(200, """{"status":"disconnected"}"""),
            DatabaseReply(200, """{"status":"connected","notes":[{"id":"n","text":"t","colour":"GOLD"}]}"""),
        )

        assertThat(replies.map { reply -> notesReader.answerOf(reply).status }).containsExactly(
            AgendaStatus.NOT_RECEIVED,
            AgendaStatus.OLD_ORGANIZER,
            AgendaStatus.NOT_RECEIVED,
            AgendaStatus.NOT_RECEIVED,
            AgendaStatus.DISCONNECTED,
            AgendaStatus.NOT_RECEIVED,
        )
    }
}
