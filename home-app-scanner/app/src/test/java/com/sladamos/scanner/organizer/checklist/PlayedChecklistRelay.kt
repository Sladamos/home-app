package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.AgendaStatus
import com.sladamos.scanner.organizer.OrganizerAnswer

class PlayedChecklistRelay : ChecklistRelay {

    var status = AgendaStatus.RECEIVED
    var checklists = emptyList<Checklist>()
    var answerTo: (ChecklistChange) -> OrganizerAnswer = { OrganizerAnswer.SAVED }
    val sent = mutableListOf<ChecklistChange>()

    override fun checklists(phoneConnection: PhoneConnection): ChecklistsAnswer {
        return ChecklistsAnswer(status, if (status == AgendaStatus.RECEIVED) checklists else emptyList())
    }

    override fun send(phoneConnection: PhoneConnection, checklistChange: ChecklistChange): OrganizerAnswer {
        sent += checklistChange
        return answerTo(checklistChange)
    }

    fun goOffline() {
        status = AgendaStatus.NOT_RECEIVED
        answerTo = { OrganizerAnswer.NOT_DELIVERED }
    }
}
