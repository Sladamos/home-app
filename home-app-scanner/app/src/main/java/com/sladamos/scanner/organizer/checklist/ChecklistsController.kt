package com.sladamos.scanner.organizer.checklist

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

class ChecklistsController(
    private val checklistTools: ChecklistTools,
    private val connectionController: ConnectionController,
    private val coroutineScope: CoroutineScope,
) {

    val checklistsState = ChecklistsState()
    private val checklistStore = checklistTools.checklistStore
    private val oneReading = Mutex()
    private val changedChecklists = ChangedChecklists()
    private val checklistDelivery = ChecklistDelivery(checklistStore, checklistTools.checklistRelay)
    private val blanks = Regex("\\s+")

    init {
        phoneConnection()?.let { phoneConnection -> show(phoneConnection) }
    }

    fun tick(checklist: Checklist, checklistItem: ChecklistItem) {
        checklistsState.toast = null
        changeItems(checklist.id, listOf(ChecklistItemChange(checklistItem.id, null, !checklistItem.checked)))
    }

    fun add(checklist: Checklist, text: String) {
        val tidyText = text.trim().replace(blanks, " ")
        if (tidyText.isNotEmpty()) {
            checklistsState.toast = null
            val itemChange = ChecklistItemChange(UUID.randomUUID().toString(), tidyText, false)
            changeItems(checklist.id, listOf(itemChange))
        }
    }

    fun restart(checklist: Checklist) {
        val ticked = checklist.checkedItems().map { item -> ChecklistItemChange(item.id, null, true) }
        val undo = ChecklistStep(ChecklistChangeKind.ITEMS, checklist.id, ticked)
        checklistsState.toast = ChecklistToast(R.string.checklist_restarted, null, undo)
        changeItems(checklist.id, ticked.map { itemChange -> itemChange.copy(checked = false) })
    }

    fun archive(checklist: Checklist) {
        val undo = ChecklistStep(ChecklistChangeKind.RESTORED, checklist.id, emptyList())
        checklistsState.toast = ChecklistToast(R.string.checklist_archived, checklist.name, undo)
        change(ChecklistStep(ChecklistChangeKind.ARCHIVED, checklist.id, emptyList()))
    }

    fun undo() {
        val undo = checklistsState.toast?.undo ?: return
        checklistsState.toast = ChecklistToast(R.string.organizer_undone, null, null)
        change(undo)
    }

    fun hideToast() {
        checklistsState.toast = null
    }

    fun readAgain() {
        checklistsState.agendaView = AgendaView.LOADING
        coroutineScope.launch { refresh() }
    }

    suspend fun refresh() {
        val phoneConnection = phoneConnection() ?: return
        oneReading.withLock { read(phoneConnection) }
    }

    private fun changeItems(checklistId: String, items: List<ChecklistItemChange>) {
        change(ChecklistStep(ChecklistChangeKind.ITEMS, checklistId, items))
    }

    private fun change(checklistStep: ChecklistStep) {
        val phoneConnection = phoneConnection() ?: return
        val (kind, checklistId, items) = checklistStep
        val changedOn = checklistTools.today()
        val checklistChange = ChecklistChange(phoneConnection.projectUrl, kind, checklistId, items, changedOn)
        checklistStore.addChange(checklistChange)
        checklistTools.organizerSendingSchedule.sendWhenOnline()
        show(phoneConnection)
        coroutineScope.launch { refresh() }
    }

    private suspend fun read(phoneConnection: PhoneConnection) {
        val organizerAnswer = withContext(checklistTools.networkDispatcher) {
            checklistDelivery.deliverWaiting(phoneConnection)
        }
        val checklistsAnswer = withContext(checklistTools.networkDispatcher) {
            checklistTools.checklistRelay.checklists(phoneConnection)
        }
        if (phoneConnection() != phoneConnection) {
            return
        }
        if (checklistsAnswer.status == AgendaStatus.DISCONNECTED) {
            checklistStore.forgetKnown()
            connectionController.disconnectedByComputer()
            return
        }
        if (checklistsAnswer.status == AgendaStatus.RECEIVED) {
            checklistStore.saveKnown(KnownChecklists(phoneConnection.projectUrl, checklistsAnswer.checklists))
        }
        val offline = checklistsAnswer.status == AgendaStatus.NOT_RECEIVED
        checklistsState.agendaView = if (offline) AgendaView.OFFLINE else AgendaView.READY
        checklistsState.notice = noticeOf(organizerAnswer, checklistsAnswer)
        show(phoneConnection)
    }

    private fun noticeOf(organizerAnswer: OrganizerAnswer, checklistsAnswer: ChecklistsAnswer): Int? {
        return when {
            checklistsAnswer.status == AgendaStatus.OLD_ORGANIZER -> R.string.organizer_old
            organizerAnswer == OrganizerAnswer.TOO_MANY -> R.string.checklist_too_many
            else -> null
        }
    }

    private fun show(phoneConnection: PhoneConnection) {
        val known = checklistStore.readKnown(phoneConnection.projectUrl)
        val checklistChanges = checklistStore.readChanges(phoneConnection.projectUrl)
        checklistsState.checklists = changedChecklists.after(known, checklistChanges)
        checklistsState.waitingItems =
            checklistChanges.flatMap { change -> change.items }.map { itemChange -> itemChange.id }.toSet()
    }

    private fun phoneConnection(): PhoneConnection? {
        return connectionController.connectionState.savedConnection?.phoneConnection
    }
}
