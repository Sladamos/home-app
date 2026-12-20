package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer
import com.sladamos.scanner.organizer.OrganizerReplyReader
import com.sladamos.scanner.organizer.PhoneFunctions
import com.sladamos.scanner.organizer.TaskOperation

class DatabaseChecklistRelay(
    private val phoneFunctions: PhoneFunctions,
    private val organizerReplyReader: OrganizerReplyReader,
) : ChecklistRelay {

    private val checklistsText = ChecklistsText()
    private val checklistsReader = ChecklistsReader(checklistsText)

    override fun checklists(phoneConnection: PhoneConnection): ChecklistsAnswer {
        val reading = TaskOperation("organizer_checklists", emptyMap())
        val databaseReply = phoneFunctions.replyOf(phoneConnection, reading)
        return checklistsReader.answerOf(databaseReply)
    }

    override fun send(phoneConnection: PhoneConnection, checklistChange: ChecklistChange): OrganizerAnswer {
        val databaseReply = phoneFunctions.replyOf(phoneConnection, operationOf(checklistChange))
        return organizerReplyReader.answerOf(databaseReply)
    }

    private fun operationOf(checklistChange: ChecklistChange): TaskOperation {
        val checklistId = "list_id" to checklistChange.checklistId
        if (checklistChange.kind == ChecklistChangeKind.ITEMS) {
            val items = checklistsText.itemsToSend(checklistChange.items)
            return TaskOperation("change_phone_checklist", mapOf(checklistId, "items" to items))
        }
        return TaskOperation(
            "archive_phone_checklist",
            mapOf(
                checklistId,
                "archived" to (checklistChange.kind == ChecklistChangeKind.ARCHIVED),
                "changed_on" to checklistChange.changedOn.toString(),
            ),
        )
    }
}
