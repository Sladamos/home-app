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
    private val longestSentenceDescription = 3000
    private val longestDescription = 4000
    private val oneReading = Mutex()
    private val taskOperations = TaskOperations({ today() }, { UUID.randomUUID().toString() })
    private val organizerDelivery = OrganizerDelivery(organizerTools.organizerStore, organizerTools.organizerRelay)

    init {
        organizerState.text = organizerTools.organizerStore.readDraft()
        organizerState.description = organizerTools.organizerStore.readDescriptionDraft()
    }

    fun write(text: String) {
        organizerState.text = text.take(longestText)
        organizerTools.organizerStore.saveDraft(organizerState.text)
    }

    fun writeDescription(description: String) {
        organizerState.description = description.take(longestSentenceDescription)
        organizerTools.organizerStore.saveDescriptionDraft(organizerState.description)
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
        val description = organizerState.description.trim()
        val writtenSentence =
            WrittenSentence(id, phoneConnection.projectUrl, text, description, organizerTools.now())
        organizerTools.organizerStore.changeSentences { writtenSentences -> writtenSentences + writtenSentence }
        write("")
        writeDescription("")
        organizerTools.organizerSendingSchedule.sendWhenOnline()
        showSentences(phoneConnection)
        coroutineScope.launch {
            refresh()
            val waits = organizerState.sentences.any { sentence -> sentence.id == id }
            showToast(if (waits) R.string.organizer_sent_later else R.string.organizer_sent)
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

    fun move(agendaTask: AgendaTask, newDue: TaskDue, wholeSchedule: Boolean) {
        val moving = taskOperations.reschedule(agendaTask, newDue, wholeSchedule)
        val undo = taskOperations.undoReschedule(agendaTask, newDue)
        change(moving, OrganizerToast(R.string.organizer_moved, newDue, undo))
    }

    fun openDescription(agendaTask: AgendaTask) {
        val description = agendaTask.description
        organizerState.describing =
            DescriptionDraft(agendaTask.id, agendaTask.title, description, description, null)
    }

    fun changeDescription(text: String) {
        if (!organizerState.changing) {
            organizerState.describing = organizerState.describing?.copy(text = text.take(longestDescription))
        }
    }

    fun closeDescription() {
        organizerState.describing = null
    }

    fun saveDescription() {
        val phoneConnection = phoneConnection() ?: return
        val descriptionDraft = organizerState.describing ?: return
        if (!descriptionDraft.changed) {
            closeDescription()
            return
        }
        if (organizerState.changing) {
            return
        }
        organizerState.changing = true
        coroutineScope.launch {
            val organizerAnswer = apply(phoneConnection, taskOperations.describe(descriptionDraft))
            if (organizerAnswer == OrganizerAnswer.SAVED) {
                closeDescription()
            }
            refresh()
            showDescribed(organizerAnswer, descriptionDraft)
        }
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

    private fun showDescribed(organizerAnswer: OrganizerAnswer, descriptionDraft: DescriptionDraft) {
        when (organizerAnswer) {
            OrganizerAnswer.SAVED -> showToast(R.string.organizer_saved)
            OrganizerAnswer.DISCONNECTED -> closeDescription()
            else -> {
                val current = organizerState.agenda?.tasks?.find { task -> task.id == descriptionDraft.taskId }
                val opened = current?.description ?: descriptionDraft.opened
                val problem = problemOf(organizerAnswer)
                organizerState.describing = organizerState.describing?.copy(opened = opened, problem = problem)
            }
        }
    }

    private fun problemOf(organizerAnswer: OrganizerAnswer): Int {
        return when (organizerAnswer) {
            OrganizerAnswer.CHANGED -> R.string.organizer_changed
            OrganizerAnswer.OLD_ORGANIZER -> R.string.organizer_old
            else -> R.string.organizer_not_saved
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
            OrganizerAnswer.DISCONNECTED -> Unit
            else -> showToast(problemOf(organizerAnswer))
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
            agendaAnswer.status == AgendaStatus.OLD_ORGANIZER ||
                organizerAnswer == OrganizerAnswer.OLD_ORGANIZER -> OrganizerNotice.OLD_ORGANIZER
            organizerAnswer == OrganizerAnswer.TOO_MANY -> OrganizerNotice.TOO_MANY
            else -> organizerState.notice?.takeIf { notice -> notice == OrganizerNotice.NO_VOICE }
        }
    }

    private fun showSentences(phoneConnection: PhoneConnection) {
        organizerState.sentences = organizerTools.organizerStore.readSentences()
            .filter { writtenSentence -> writtenSentence.projectUrl == phoneConnection.projectUrl }
            .reversed()
    }

    private fun showToast(text: Int) {
        organizerState.toast = OrganizerToast(text, null, null)
    }

    private fun seen(agendaTask: AgendaTask): SeenTask = SeenTask(agendaTask.id, agendaTask.due?.date)

    private fun today(): LocalDate = organizerTools.now().toLocalDate()

    private fun phoneConnection(): PhoneConnection? {
        return connectionController.connectionState.savedConnection?.phoneConnection
    }
}
