package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.R
import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.ConnectionTools
import com.sladamos.scanner.connection.InMemoryConnectionStore
import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.connection.PhoneKeys
import com.sladamos.scanner.connection.PhonePairingCodeReader
import com.sladamos.scanner.connection.PlayedConnectionRelay
import com.sladamos.scanner.connection.SavedConnection
import com.sladamos.scanner.organizer.AgendaStatus
import com.sladamos.scanner.organizer.AgendaView
import com.sladamos.scanner.organizer.CountedOrganizerSendingSchedule
import com.sladamos.scanner.organizer.OrganizerAnswer
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class NotesControllerTest {

    private val phoneConnection = PhoneConnection("https://abc.supabase.co", "k", "phone", "key")
    private val drill = StickyNote("drill", "Wiertarka", NoteColour.PINK)
    private val book = StickyNote("book", "Książka", NoteColour.BLUE)
    private val notesStore = InMemoryNotesStore()
    private val notesRelay = PlayedNotesRelay()
    private val organizerSendingSchedule = CountedOrganizerSendingSchedule()
    private val coroutineScope = CoroutineScope(Dispatchers.Unconfined)
    private val connectionController = ConnectionController(
        ConnectionTools(
            PhonePairingCodeReader(),
            PlayedConnectionRelay(),
            InMemoryConnectionStore(SavedConnection(phoneConnection, null)),
            PhoneKeys(),
            Dispatchers.Unconfined,
        ),
        coroutineScope,
    )
    private val notesController = controller()
    private val notesState = notesController.notesState

    private fun controller(): NotesController {
        val today = { LocalDate.of(2026, 12, 19) }
        val notesTools =
            NotesTools(notesStore, notesRelay, organizerSendingSchedule, today, Dispatchers.Unconfined)
        return NotesController(notesTools, connectionController, coroutineScope)
    }

    private fun receive(vararg stickyNotes: StickyNote) {
        notesRelay.stickyNotes = stickyNotes.toList()
        runBlocking { notesController.refresh() }
    }

    private fun shown(): List<StickyNote> = notesState.shownNotes.map { shownNote -> shownNote.stickyNote }

    @Test
    fun showsNotesAndKeepsThemForTimesWithoutInternet() {
        assertThat(notesState.agendaView).isEqualTo(AgendaView.LOADING)
        receive(drill, book)
        assertThat(notesState.agendaView).isEqualTo(AgendaView.READY)

        notesRelay.goOffline()
        runBlocking { notesController.refresh() }

        assertThat(notesState.agendaView).isEqualTo(AgendaView.OFFLINE)
        assertThat(shown()).containsExactly(drill, book)
        assertThat(controller().notesState.shownNotes).hasSize(2)
    }

    @Test
    fun addsANoteInTheColourOfTheFirstOne() {
        receive(drill)
        notesController.openNew()
        assertThat(notesState.draft).isEqualTo(NoteDraft(null, "", NoteColour.PINK))
        notesController.write(NoteDraft(null, "  Filmy\n", NoteColour.PINK))

        notesController.save()

        val sent = notesRelay.sent.single()
        assertThat(sent.kind).isEqualTo(NoteChangeKind.WRITTEN)
        assertThat(sent.stickyNote.text).isEqualTo("Filmy")
        assertThat(sent.seenText).isNull()
        assertThat(notesState.draft).isNull()
        assertThat(notesState.toast?.text).isEqualTo(R.string.note_added)
    }

    @Test
    fun sendsAChangedNoteWithTheTextThatWasSeen() {
        receive(drill)
        notesController.open(drill)
        notesController.write(NoteDraft(drill, "Wiertarka Tomka", NoteColour.PINK))

        notesController.save()

        assertThat(notesRelay.sent.single().seenText).isEqualTo("Wiertarka")
        assertThat(notesState.toast?.text).isEqualTo(R.string.organizer_saved)
    }

    @Test
    fun keepsANoteWrittenWithoutInternetAndSendsItLater() {
        notesRelay.goOffline()
        notesController.openNew()
        notesController.write(NoteDraft(null, "Filmy", NoteColour.GREEN))
        notesController.save()

        assertThat(notesState.shownNotes.single().waits).isTrue()
        assertThat(notesState.toast?.text).isEqualTo(R.string.organizer_sent_later)
        assertThat(organizerSendingSchedule.schedules).isEqualTo(1)

        notesRelay.answerTo = { OrganizerAnswer.SAVED }
        notesRelay.status = AgendaStatus.RECEIVED
        receive(notesState.shownNotes.single().stickyNote)
        assertThat(notesState.shownNotes.single().waits).isFalse()
        assertThat(notesStore.changes).isEmpty()
    }

    @Test
    fun settlesANoteAndBringsItBack() {
        receive(drill, book)
        notesRelay.goOffline()
        notesController.open(drill)
        notesController.settle(drill)
        assertThat(shown()).containsExactly(book)
        assertThat(notesState.draft).isNull()
        assertThat(notesState.toast).isEqualTo(NoteToast(R.string.note_settled, drill))

        notesController.undo()

        assertThat(shown()).containsExactly(drill, book)
        assertThat(notesStore.changes.map { noteChange -> noteChange.kind })
            .containsExactly(NoteChangeKind.SETTLED, NoteChangeKind.RESTORED)
        notesController.undo()
        assertThat(notesStore.changes).hasSize(2)
    }

    @Test
    fun savesNoEmptyNoteAndKeepsAnUnfinishedOne() {
        notesController.openNew()
        notesController.write(NoteDraft(null, " \n", NoteColour.YELLOW))
        notesController.save()
        assertThat(notesRelay.sent).isEmpty()

        val unfinished = NoteDraft(null, "Filmy", NoteColour.YELLOW)
        notesController.write(unfinished)
        assertThat(controller().notesState.draft).isEqualTo(unfinished)
        notesController.close()
        assertThat(controller().notesState.draft).isNull()
    }

    @Test
    fun knowsWhatWouldBeLost() {
        assertThat(NoteDraft(null, " ", NoteColour.PINK).changed()).isFalse()
        assertThat(NoteDraft(null, "a", NoteColour.PINK).changed()).isTrue()
        assertThat(NoteDraft(drill, "Wiertarka ", NoteColour.PINK).changed()).isFalse()
        assertThat(NoteDraft(drill, "Wiertarka", NoteColour.BLUE).changed()).isTrue()
        assertThat(NoteDraft(drill, "", NoteColour.PINK).changed()).isTrue()
        assertThat(NoteDraft(null, "", NoteColour.PINK).written("n".repeat(1200)).text).hasSize(1000)
    }

    @Test
    fun tellsWhenTheComputerCannotTakeNotes() {
        notesRelay.status = AgendaStatus.OLD_ORGANIZER
        runBlocking { notesController.refresh() }
        assertThat(notesState.notice).isEqualTo(R.string.organizer_old)

        notesRelay.status = AgendaStatus.RECEIVED
        notesRelay.answerTo = { OrganizerAnswer.TOO_MANY }
        notesController.write(NoteDraft(null, "Filmy", NoteColour.GREEN))
        notesController.save()
        assertThat(notesState.notice).isEqualTo(R.string.note_too_many)
        assertThat(shown().map { stickyNote -> stickyNote.text }).containsExactly("Filmy")
    }

    @Test
    fun forgetsNotesWhenTheComputerDisconnectedThePhone() {
        receive(drill)
        notesRelay.status = AgendaStatus.DISCONNECTED

        runBlocking { notesController.refresh() }

        assertThat(notesStore.known).isNull()
        assertThat(connectionController.connectionState.savedConnection).isNull()
    }
}
