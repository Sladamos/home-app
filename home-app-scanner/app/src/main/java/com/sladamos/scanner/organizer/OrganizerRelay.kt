package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDate

interface OrganizerRelay {

    fun agenda(phoneConnection: PhoneConnection, today: LocalDate): AgendaAnswer

    fun send(phoneConnection: PhoneConnection, writtenSentence: WrittenSentence): OrganizerAnswer

    fun apply(phoneConnection: PhoneConnection, taskOperation: TaskOperation): OrganizerAnswer
}
