package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.R
import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.AgendaStatus
import com.sladamos.scanner.organizer.AgendaView
import com.sladamos.scanner.organizer.OrganizerAnswer
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class NotesController(
    private val notesTools: NotesTools,
    private val connectionController: ConnectionController,
    private val coroutineScope: CoroutineScope,
) {

    val notesState = NotesState()
    private val notesStore = notesTools.notesStore
    private val oneReading = Mutex()
    private val notesOnBoard = NotesOnBoard()
    private val noteDelivery = NoteDelivery(notesStore, notesTools.notesRelay)

    init {
        notesState.draft = notesStore.readDraft()
        phoneConnection()?.let { phoneConnection -> show(phoneConnection) }
    }

    fun openNew() {
        val colour = notesState.shownNotes.firstOrNull()?.stickyNote?.colour ?: NoteColour.YELLOW
        write(NoteDraft(null, "", colour))
    }

    fun open(stickyNote: StickyNote) {
        write(NoteDraft(stickyNote, stickyNote.text, stickyNote.colour))
    }

    fun write(noteDraft: NoteDraft) {
        notesState.toast = null
        keepDraft(noteDraft)
    }

    fun close() {
        keepDraft(null)
    }

    fun save() {
        val noteDraft = notesState.draft ?: return
        val text = noteDraft.text.trim()
        if (text.isEmpty()) {
            return
        }
        val opened = noteDraft.opened
        val stickyNote = StickyNote(opened?.id ?: UUID.randomUUID().toString(), text, noteDraft.colour)
        if (!change(NoteChangeKind.WRITTEN, stickyNote, opened?.text)) {
            return
        }
        close()
        coroutineScope.launch {
            refresh()
            val saved = if (opened == null) R.string.note_added else R.string.organizer_saved
            val offline = notesState.agendaView == AgendaView.OFFLINE
            notesState.toast = NoteToast(if (offline) R.string.organizer_sent_later else saved, null)
        }
    }

    fun settle(stickyNote: StickyNote) {
        if (change(NoteChangeKind.SETTLED, stickyNote, null)) {
            close()
            notesState.toast = NoteToast(R.string.note_settled, stickyNote)
            coroutineScope.launch { refresh() }
        }
    }

    fun undo() {
        val settled = notesState.toast?.settled ?: return
        if (change(NoteChangeKind.RESTORED, settled, null)) {
            notesState.toast = NoteToast(R.string.organizer_undone, null)
            coroutineScope.launch { refresh() }
        }
    }

    fun hideToast() {
        notesState.toast = null
    }

    fun readAgain() {
        notesState.agendaView = AgendaView.LOADING
        coroutineScope.launch { refresh() }
    }

    suspend fun refresh() {
        val phoneConnection = phoneConnection() ?: return
        oneReading.withLock { read(phoneConnection) }
    }

    private fun change(kind: NoteChangeKind, stickyNote: StickyNote, seenText: String?): Boolean {
        val phoneConnection = phoneConnection() ?: return false
        val noteChange = NoteChange(phoneConnection.projectUrl, kind, stickyNote, seenText, notesTools.today())
        notesStore.addChange(noteChange)
        notesTools.organizerSendingSchedule.sendWhenOnline()
        show(phoneConnection)
        return true
    }

    private suspend fun read(phoneConnection: PhoneConnection) {
        val organizerAnswer = withContext(notesTools.networkDispatcher) {
            noteDelivery.deliverWaiting(phoneConnection)
        }
        val notesAnswer = withContext(notesTools.networkDispatcher) {
            notesTools.notesRelay.stickyNotes(phoneConnection)
        }
        if (phoneConnection() != phoneConnection) {
            return
        }
        if (notesAnswer.status == AgendaStatus.DISCONNECTED) {
            notesStore.forgetKnown()
            connectionController.disconnectedByComputer()
            return
        }
        if (notesAnswer.status == AgendaStatus.RECEIVED) {
            notesStore.saveKnown(KnownNotes(phoneConnection.projectUrl, notesAnswer.stickyNotes))
        }
        val offline = notesAnswer.status == AgendaStatus.NOT_RECEIVED
        notesState.agendaView = if (offline) AgendaView.OFFLINE else AgendaView.READY
        notesState.notice = noticeOf(organizerAnswer, notesAnswer)
        show(phoneConnection)
    }

    private fun noticeOf(organizerAnswer: OrganizerAnswer, notesAnswer: NotesAnswer): Int? {
        return when {
            notesAnswer.status == AgendaStatus.OLD_ORGANIZER -> R.string.organizer_old
            organizerAnswer == OrganizerAnswer.TOO_MANY -> R.string.note_too_many
            else -> null
        }
    }

    private fun show(phoneConnection: PhoneConnection) {
        val known = notesStore.readKnown(phoneConnection.projectUrl)
        val noteChanges = notesStore.readChanges(phoneConnection.projectUrl)
        notesState.shownNotes = notesOnBoard.shown(known.orEmpty(), noteChanges)
    }

    private fun keepDraft(noteDraft: NoteDraft?) {
        notesState.draft = noteDraft
        notesStore.saveDraft(noteDraft)
    }

    private fun phoneConnection(): PhoneConnection? {
        return connectionController.connectionState.savedConnection?.phoneConnection
    }
}
