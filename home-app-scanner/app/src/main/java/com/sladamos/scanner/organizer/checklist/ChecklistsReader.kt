package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.connection.DatabaseReply
import com.sladamos.scanner.organizer.AgendaStatus
import org.json.JSONException
import org.json.JSONObject

class ChecklistsReader(private val checklistsText: ChecklistsText) {

    private val answered = 200..299
    private val missingFunction = 404
    private val disconnected = "disconnected"

    fun answerOf(databaseReply: DatabaseReply?): ChecklistsAnswer {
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

    private fun answerOf(json: JSONObject): ChecklistsAnswer {
        if (json.getString("status") == disconnected) {
            return without(AgendaStatus.DISCONNECTED)
        }
        val checklists = checklistsText.checklistsIn(json.getJSONArray("lists"))
        return ChecklistsAnswer(AgendaStatus.RECEIVED, checklists)
    }

    private fun without(agendaStatus: AgendaStatus): ChecklistsAnswer = ChecklistsAnswer(agendaStatus, emptyList())
}
