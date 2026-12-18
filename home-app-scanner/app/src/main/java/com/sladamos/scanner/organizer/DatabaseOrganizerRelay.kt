package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseAddress
import com.sladamos.scanner.connection.DatabaseCall
import com.sladamos.scanner.connection.DatabaseFunctions
import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.connection.PhoneConnection
import java.time.LocalDate
import org.json.JSONObject

class DatabaseOrganizerRelay(
    private val databaseFunctions: DatabaseFunctions,
    private val agendaReader: AgendaReader,
    private val organizerReplyReader: OrganizerReplyReader,
) : OrganizerRelay {

    private val timeoutMillis = 10_000

    override fun agenda(phoneConnection: PhoneConnection, today: LocalDate): AgendaAnswer {
        val reading = TaskOperation("organizer_agenda", mapOf("phone_day" to today.toString()))
        val databaseReply = replyOf(phoneConnection, reading)
        return agendaReader.answerOf(databaseReply)
    }

    override fun send(phoneConnection: PhoneConnection, writtenSentence: WrittenSentence): OrganizerAnswer {
        val arguments = mapOf(
            "task_id" to writtenSentence.id,
            "task_text" to writtenSentence.text,
            "written_at" to writtenSentence.writtenAt.toString(),
        )
        return apply(phoneConnection, TaskOperation("put_phone_task", arguments))
    }

    override fun apply(phoneConnection: PhoneConnection, taskOperation: TaskOperation): OrganizerAnswer {
        val databaseReply = replyOf(phoneConnection, taskOperation)
        return organizerReplyReader.answerOf(databaseReply)
    }

    private fun replyOf(phoneConnection: PhoneConnection, taskOperation: TaskOperation): DatabaseReply? {
        val arguments = JSONObject()
            .put("phone_id", phoneConnection.phoneId)
            .put("phone_key", phoneConnection.phoneKey)
        taskOperation.arguments.forEach { (name, value) -> arguments.put(name, value ?: JSONObject.NULL) }
        val databaseAddress = DatabaseAddress(phoneConnection.projectUrl, phoneConnection.publishableKey)
        val databaseCall = DatabaseCall(taskOperation.function, arguments, timeoutMillis)
        return databaseFunctions.replyOf(databaseAddress, databaseCall)
    }
}
