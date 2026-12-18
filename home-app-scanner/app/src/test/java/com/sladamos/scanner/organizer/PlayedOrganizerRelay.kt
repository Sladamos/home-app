package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDate

class PlayedOrganizerRelay : OrganizerRelay {

    var agendaAnswer = AgendaAnswer(AgendaStatus.NOT_RECEIVED, null)
    var sentenceAnswer = OrganizerAnswer.ADDED
    var operationAnswer = OrganizerAnswer.DONE
    val calls = mutableListOf<String>()
    val operations = mutableListOf<TaskOperation>()

    override fun agenda(phoneConnection: PhoneConnection, today: LocalDate): AgendaAnswer {
        calls += "agenda $today"
        return agendaAnswer
    }

    override fun send(phoneConnection: PhoneConnection, writtenSentence: WrittenSentence): OrganizerAnswer {
        calls += writtenSentence.text
        return if (writtenSentence.text == "?") OrganizerAnswer.WRONG_TASK else sentenceAnswer
    }

    override fun apply(phoneConnection: PhoneConnection, taskOperation: TaskOperation): OrganizerAnswer {
        calls += taskOperation.function
        operations += taskOperation
        return operationAnswer
    }
}
