package com.sladamos.scanner.organizer.note

import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class NotesOnBoardTest {

    private val drill = StickyNote("drill", "Wiertarka", NoteColour.YELLOW)
    private val book = StickyNote("book", "Książka", NoteColour.BLUE)
    private val films = StickyNote("films", "Filmy", NoteColour.PINK)
    private val known = listOf(drill, book)

    private fun change(kind: NoteChangeKind, stickyNote: StickyNote): NoteChange {
        return NoteChange("https://abc.supabase.co", kind, stickyNote, null, LocalDate.of(2026, 12, 19))
    }

    private fun shown(vararg noteChanges: NoteChange): List<ShownNote> {
        return NotesOnBoard().shown(known, noteChanges.toList())
    }

    @Test
    fun putsANewNoteInFrontAndAChangedOneWhereItWas() {
        val changedBook = book.copy(text = "Książka u babci")

        val shownNotes =
            shown(change(NoteChangeKind.WRITTEN, films), change(NoteChangeKind.WRITTEN, changedBook))

        assertThat(shownNotes)
            .containsExactly(ShownNote(films, true), ShownNote(drill, false), ShownNote(changedBook, true))
    }

    @Test
    fun hidesASettledNoteAndBringsItBackToItsPlace() {
        val settled = change(NoteChangeKind.SETTLED, drill)

        assertThat(shown(settled)).containsExactly(ShownNote(book, false))
        assertThat(shown(settled, change(NoteChangeKind.RESTORED, drill)))
            .containsExactly(ShownNote(drill, true), ShownNote(book, false))
    }

    @Test
    fun bringsBackANoteThatTheComputerAlreadyThrewAway() {
        assertThat(shown(change(NoteChangeKind.RESTORED, films)).first()).isEqualTo(ShownNote(films, true))
        assertThat(shown(change(NoteChangeKind.SETTLED, films))).hasSize(2)
    }
}
