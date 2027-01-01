package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDate

class DatabaseOrganizerRelay(
    private val organizerCalls: OrganizerCalls,
    private val agendaReader: AgendaReader,
    private val organizerReplyReader: OrganizerReplyReader,
) : OrganizerRelay {

    private val phoneTaskPlans = PhoneTaskPlans(TaskSentenceReader())

    override fun agenda(phoneConnection: PhoneConnection, today: LocalDate): AgendaAnswer {
        val reading = TaskOperation("organizer_agenda", mapOf("phone_day" to today.toString()))
        val databaseReply = organizerCalls.replyOf(phoneConnection, reading)
        return agendaReader.answerOf(databaseReply)
    }

    override fun send(phoneConnection: PhoneConnection, writtenSentence: WrittenSentence): OrganizerAnswer {
        val planned = apply(phoneConnection, phoneTaskPlans.operationOf(writtenSentence))
        if (planned != OrganizerAnswer.OLD_ORGANIZER) {
            return planned
        }
        return apply(phoneConnection, phoneTaskPlans.toBeChecked(writtenSentence))
    }

    override fun apply(phoneConnection: PhoneConnection, taskOperation: TaskOperation): OrganizerAnswer {
        val databaseReply = organizerCalls.replyOf(phoneConnection, taskOperation)
        return organizerReplyReader.answerOf(databaseReply)
    }
}
