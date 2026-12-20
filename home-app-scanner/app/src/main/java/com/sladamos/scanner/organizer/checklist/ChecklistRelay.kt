package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.connection.PhoneConnection
import com.sladamos.scanner.organizer.OrganizerAnswer

interface ChecklistRelay {

    fun checklists(phoneConnection: PhoneConnection): ChecklistsAnswer

    fun send(phoneConnection: PhoneConnection, checklistChange: ChecklistChange): OrganizerAnswer
}
