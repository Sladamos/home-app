package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer
import java.time.LocalDate
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class NoteDeliveryTest {

    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "k", "phone", "key")
    private val notesStore = InMemoryNotesStore()
    private val notesRelay = PlayedNotesRelay()
    private val noteDelivery = NoteDelivery(notesStore, notesRelay)
    private val written = change("drill", NoteChangeKind.WRITTEN)
    private val settled = change("drill", NoteChangeKind.SETTLED)
    private val other = change("book", NoteChangeKind.WRITTEN)

    private fun change(id: String, kind: NoteChangeKind): NoteChange {
        val stickyNote = StickyNote(id, id, NoteColour.YELLOW)
        return NoteChange(phoneConnection.projectUrl, kind, stickyNote, null, LocalDate.of(2026, 12, 19))
    }

    private fun deliver(vararg noteChanges: NoteChange): OrganizerAnswer {
        notesStore.changes = noteChanges.toList()
        return noteDelivery.deliverWaiting(phoneConnection)
    }

    @Test
    fun sendsChangesInTheirOrderOnce() {
        assertThat(deliver(written, settled)).isEqualTo(OrganizerAnswer.SAVED)
        noteDelivery.deliverWaiting(phoneConnection)

        assertThat(notesRelay.sent).containsExactly(written, settled)
        assertThat(notesStore.changes).isEmpty()
    }

    @Test
    fun keepsEverythingFromTheFirstChangeThatDidNotArrive() {
        notesRelay.answerTo = { noteChange ->
            if (noteChange == written) OrganizerAnswer.SAVED else OrganizerAnswer.NOT_DELIVERED
        }

        assertThat(deliver(written, settled, other)).isEqualTo(OrganizerAnswer.NOT_DELIVERED)

        assertThat(notesStore.changes).containsExactly(settled, other)
        assertThat(notesRelay.sent).containsExactly(written, settled)
    }

    @Test
    fun keepsARefusedNoteWithItsLaterChangesAndSendsTheOthers() {
        notesRelay.answerTo = { noteChange ->
            if (noteChange == written) OrganizerAnswer.TOO_MANY else OrganizerAnswer.SAVED
        }

        assertThat(deliver(written, settled, other)).isEqualTo(OrganizerAnswer.TOO_MANY)

        assertThat(notesStore.changes).containsExactly(written, settled)
        assertThat(notesRelay.sent).containsExactly(written, other)
    }

    @Test
    fun neverSendsWhatWasMeantForAnotherHomeApp() {
        deliver(written.copy(projectUrl = "https://other.supabase.co"))

        assertThat(notesRelay.sent).isEmpty()
        assertThat(notesStore.changes).hasSize(1)
    }
}
