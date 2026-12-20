package com.sladamos.scanner.organizer.checklist

import androidx.compose.runtime.Composable
import com.sladamos.scanner.WhileVisible
import com.sladamos.scanner.organizer.AgendaView

class ChecklistsView(private val checklistsController: ChecklistsController) {

    private val repeatMillis = 60_000L
    private val offlineRepeatMillis = 10_000L
    private val whileVisible = WhileVisible()

    @Composable
    fun KeepFresh() {
        val offline = checklistsController.checklistsState.agendaView == AgendaView.OFFLINE
        whileVisible.Repeat(if (offline) offlineRepeatMillis else repeatMillis) { checklistsController.refresh() }
    }

    fun opened(checklistId: String?): Checklist? {
        return checklistsController.checklistsState.checklists
            .firstOrNull { checklist -> checklist.id == checklistId }
    }
}
