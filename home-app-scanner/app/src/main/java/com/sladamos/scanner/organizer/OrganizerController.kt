package com.sladamos.scanner.organizer

import com.sladamos.scanner.Dictation
import com.sladamos.scanner.R
import com.sladamos.scanner.connection.ConnectionController
import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class OrganizerController(
    private val organizerTools: OrganizerTools,
    private val connectionController: ConnectionController,
    private val coroutineScope: CoroutineScope,
) : Dictation {

    val organizerState = OrganizerState(today())
    private val longestText = 300
    private val oneReading = Mutex()
    private val taskOperations = TaskOperations({ today() }, { UUID.randomUUID().toString() })
    private val organizerDelivery = OrganizerDelivery(organizerTools.organizerStore, organizerTools.organizerRelay)

    init {
        organizerState.text = organizerTools.organizerStore.readDraft()
    }

    fun write(text: String) {
        organizerState.text = text.take(longestText)
        organizerTools.organizerStore.saveDraft(organizerState.text)
    }

    override fun dictated(text: String) {
        organizerState.notice = null
        val heard = text.trim()
        if (heard.isNotEmpty()) {
            write(heard)
        }
    }

    override fun voiceMissing() {
        organizerState.notice = OrganizerNotice.NO_VOICE
    }

    fun save() {
        val phoneConnection = phoneConnection() ?: return
        val text = organizerState.text.trim()
        if (text.isEmpty()) {
            return
        }
        val id = UUID.randomUUID().toString()
        val writtenSentence = WrittenSentence(id, phoneConnection.projectUrl, text, organizerTools.now())
        organizerTools.organizerStore.changeSentences { writtenSentences -> writtenSentences + writtenSentence }
        write("")
        organizerTools.organizerSendingSchedule.sendWhenOnline()
        showSentences(phoneConnection)
        coroutineScope.launch {
            refresh()
            val waits = organizerState.sentences.any { sentence -> sentence.id == id }
            showToast(if (waits) R.string.organizer_sent_later else R.string.organizer_sent, null, null)
        }
    }

    fun finish(agendaTask: AgendaTask) {
        complete(taskOperations.finish(seen(agendaTask)))
    }

    fun finishUntil(agendaTask: AgendaTask, nextDate: LocalDate) {
        val calculated = nextDate == agendaTask.nextDate
        val seenTask = seen(agendaTask)
        complete(if (calculated) taskOperations.finish(seenTask) else taskOperations.finishUntil(seenTask, nextDate))
    }

    fun finishWithoutDate(agendaTask: AgendaTask) {
        complete(taskOperations.finishWithoutDate(seen(agendaTask)))
    }

    fun undoCompletion(doneTask: DoneTask) {
        val undoing = taskOperations.undoCompletion(doneTask.completionId)
        change(undoing, OrganizerToast(R.string.organizer_undone, null, null))
    }

    fun move(agendaTask: AgendaTask, newDate: LocalDate, wholeSchedule: Boolean) {
        val moving = taskOperations.move(seen(agendaTask), newDate, wholeSchedule)
        val undo = taskOperations.undoMove(agendaTask, newDate)
        change(moving, OrganizerToast(R.string.organizer_moved, newDate, undo))
    }

    fun undo() {
        val undo = organizerState.toast?.undo ?: return
        change(undo, OrganizerToast(R.string.organizer_undone, null, null))
    }

    fun hideToast() {
        organizerState.toast = null
    }

    fun readAgain() {
        organizerState.agendaView = AgendaView.LOADING
        coroutineScope.launch { refresh() }
    }

    suspend fun refresh() {
        val phoneConnection = phoneConnection() ?: return
        oneReading.withLock { read(phoneConnection) }
    }

    private fun complete(completion: TaskOperation) {
        change(completion, OrganizerToast(R.string.organizer_done, null, taskOperations.undoOf(completion)))
    }

    private fun change(taskOperation: TaskOperation, success: OrganizerToast) {
        val phoneConnection = phoneConnection() ?: return
        if (organizerState.changing) {
            return
        }
        organizerState.changing = true
        organizerState.toast = null
        coroutineScope.launch {
            val organizerAnswer = apply(phoneConnection, taskOperation)
            refresh()
            showResult(organizerAnswer, success)
        }
    }

    private suspend fun apply(phoneConnection: PhoneConnection, taskOperation: TaskOperation): OrganizerAnswer {
        try {
            return withContext(organizerTools.networkDispatcher) {
                organizerTools.organizerRelay.apply(phoneConnection, taskOperation)
            }
        } finally {
            organizerState.changing = false
        }
    }

    private fun showResult(organizerAnswer: OrganizerAnswer, success: OrganizerToast) {
        when (organizerAnswer) {
            OrganizerAnswer.DONE, OrganizerAnswer.UNDONE, OrganizerAnswer.MOVED -> organizerState.toast = success
            OrganizerAnswer.CHANGED -> showToast(R.string.organizer_changed, null, null)
            OrganizerAnswer.DISCONNECTED -> Unit
            else -> showToast(R.string.organizer_not_saved, null, null)
        }
    }

    private suspend fun read(phoneConnection: PhoneConnection) {
        showSentences(phoneConnection)
        val today = today()
        val organizerAnswer = withContext(organizerTools.networkDispatcher) {
            organizerDelivery.deliverWaiting(phoneConnection)
        }
        val agendaAnswer = withContext(organizerTools.networkDispatcher) {
            organizerTools.organizerRelay.agenda(phoneConnection, today)
        }
        if (phoneConnection() != phoneConnection) {
            return
        }
        organizerState.today = today
        showSentences(phoneConnection)
        show(agendaAnswer)
        organizerState.notice = noticeOf(organizerAnswer, agendaAnswer)
    }

    private fun show(agendaAnswer: AgendaAnswer) {
        if (agendaAnswer.status == AgendaStatus.DISCONNECTED) {
            connectionController.disconnectedByComputer()
            return
        }
        organizerState.agenda = agendaAnswer.agenda
        organizerState.agendaView =
            if (agendaAnswer.status == AgendaStatus.NOT_RECEIVED) AgendaView.OFFLINE else AgendaView.READY
        agendaAnswer.agenda?.let { agenda -> organizerTools.agendaListener.received(agenda) }
    }

    private fun noticeOf(organizerAnswer: OrganizerAnswer, agendaAnswer: AgendaAnswer): OrganizerNotice? {
        return when {
            agendaAnswer.status == AgendaStatus.OLD_ORGANIZER -> OrganizerNotice.OLD_ORGANIZER
            organizerAnswer == OrganizerAnswer.TOO_MANY -> OrganizerNotice.TOO_MANY
            else -> organizerState.notice?.takeIf { notice -> notice == OrganizerNotice.NO_VOICE }
        }
    }

    private fun showSentences(phoneConnection: PhoneConnection) {
        organizerState.sentences = organizerTools.organizerStore.readSentences()
            .filter { writtenSentence -> writtenSentence.projectUrl == phoneConnection.projectUrl }
            .reversed()
    }

    private fun showToast(text: Int, date: LocalDate?, undo: TaskOperation?) {
        organizerState.toast = OrganizerToast(text, date, undo)
    }

    private fun seen(agendaTask: AgendaTask): SeenTask = SeenTask(agendaTask.id, agendaTask.due?.date)

    private fun today(): LocalDate = organizerTools.now().toLocalDate()

    private fun phoneConnection(): PhoneConnection? {
        return connectionController.connectionState.savedConnection?.phoneConnection
    }
}
