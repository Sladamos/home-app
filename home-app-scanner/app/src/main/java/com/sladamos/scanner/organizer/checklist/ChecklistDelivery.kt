package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer
import com.sladamos.scanner.organizer.note.DeliveryTurn

class ChecklistDelivery(private val checklistStore: ChecklistStore, private val checklistRelay: ChecklistRelay) {

    private val answersWorthRepeating =
        setOf(OrganizerAnswer.NOT_DELIVERED, OrganizerAnswer.OLD_ORGANIZER, OrganizerAnswer.DISCONNECTED)
    private val changedChecklists = ChangedChecklists()

    fun deliverWaiting(phoneConnection: PhoneConnection): OrganizerAnswer {
        return synchronized(DeliveryTurn) { deliver(phoneConnection) }
    }

    private fun deliver(phoneConnection: PhoneConnection): OrganizerAnswer {
        val refusedItems = mutableSetOf<String>()
        for (checklistChange in checklistStore.readChanges(phoneConnection.projectUrl)) {
            val itemIds = checklistChange.items.map { itemChange -> itemChange.id }
            if (itemIds.any { itemId -> itemId in refusedItems }) {
                continue
            }
            val organizerAnswer = checklistRelay.send(phoneConnection, checklistChange)
            when (organizerAnswer) {
                in answersWorthRepeating -> return organizerAnswer
                OrganizerAnswer.TOO_MANY -> refusedItems += itemIds
                OrganizerAnswer.SAVED -> keepTaken(checklistChange)
                else -> checklistStore.removeChange(checklistChange)
            }
        }
        return if (refusedItems.isEmpty()) OrganizerAnswer.SAVED else OrganizerAnswer.TOO_MANY
    }

    private fun keepTaken(checklistChange: ChecklistChange) {
        val projectUrl = checklistChange.projectUrl
        val known = checklistStore.readKnown(projectUrl)
        val taken = changedChecklists.after(known, listOf(checklistChange))
        checklistStore.saveKnown(KnownChecklists(projectUrl, taken))
        checklistStore.removeChange(checklistChange)
    }
}
