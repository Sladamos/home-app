package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.organizer.AgendaStatus
import org.json.JSONException
import org.json.JSONObject

class NotesReader(private val notesText: NotesText) {

    private val answered = 200..299
    private val missingFunction = 404
    private val disconnected = "disconnected"

    fun answerOf(databaseReply: DatabaseReply?): NotesAnswer {
        if (databaseReply?.status == missingFunction) {
            return without(AgendaStatus.OLD_ORGANIZER)
        }
        if (databaseReply == null || databaseReply.status !in answered) {
            return without(AgendaStatus.NOT_RECEIVED)
        }
        return try {
            answerOf(JSONObject(databaseReply.body))
        } catch (unreadable: JSONException) {
            without(AgendaStatus.NOT_RECEIVED)
        } catch (wrongValue: IllegalArgumentException) {
            without(AgendaStatus.NOT_RECEIVED)
        }
    }

    private fun answerOf(json: JSONObject): NotesAnswer {
        if (json.getString("status") == disconnected) {
            return without(AgendaStatus.DISCONNECTED)
        }
        return NotesAnswer(AgendaStatus.RECEIVED, notesText.notesIn(json.getJSONArray("notes")))
    }

    private fun without(agendaStatus: AgendaStatus): NotesAnswer = NotesAnswer(agendaStatus, emptyList())
}
