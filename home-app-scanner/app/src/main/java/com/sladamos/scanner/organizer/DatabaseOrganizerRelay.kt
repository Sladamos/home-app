package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDate

class DatabaseOrganizerRelay(
    private val phoneFunctions: PhoneFunctions,
    private val agendaReader: AgendaReader,
    private val organizerReplyReader: OrganizerReplyReader,
) : OrganizerRelay {

    override fun agenda(phoneConnection: PhoneConnection, today: LocalDate): AgendaAnswer {
        val reading = TaskOperation("organizer_agenda", mapOf("phone_day" to today.toString()))
        val databaseReply = phoneFunctions.replyOf(phoneConnection, reading)
        return agendaReader.answerOf(databaseReply)
    }

    override fun send(phoneConnection: PhoneConnection, writtenSentence: WrittenSentence): OrganizerAnswer {
        val arguments = mapOf(
            "task_id" to writtenSentence.id,
            "task_text" to writtenSentence.text,
            "written_at" to writtenSentence.writtenAt.toString(),
        )
        if (writtenSentence.description.isEmpty()) {
            return apply(phoneConnection, TaskOperation("put_phone_task", arguments))
        }
        val described = arguments + ("task_description" to writtenSentence.description)
        return apply(phoneConnection, TaskOperation("write_phone_task", described))
    }

    override fun apply(phoneConnection: PhoneConnection, taskOperation: TaskOperation): OrganizerAnswer {
        val databaseReply = phoneFunctions.replyOf(phoneConnection, taskOperation)
        return organizerReplyReader.answerOf(databaseReply)
    }
}
