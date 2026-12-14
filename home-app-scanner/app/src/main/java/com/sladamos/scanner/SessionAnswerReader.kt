package com.sladamos.scanner

import com.sladamos.scanner.connection.DatabaseReply
import org.json.JSONException
import org.json.JSONObject

class SessionAnswerReader {

    private val missingFunction = 404

    fun answerOf(databaseReply: DatabaseReply?): SessionAnswer {
        if (databaseReply == null) {
            return SessionAnswer(SessionStatus.NO_CONNECTION)
        }
        if (databaseReply.status == missingFunction) {
            return SessionAnswer(SessionStatus.OLD_HOME_APP)
        }
        return try {
            answerOf(JSONObject(databaseReply.body))
        } catch (unreadable: JSONException) {
            SessionAnswer(SessionStatus.NO_CONNECTION)
        }
    }

    private fun answerOf(values: JSONObject): SessionAnswer {
        return when (values.getString("status")) {
            "open" -> SessionAnswer(SessionStatus.OPEN, values.getString("session"), titleIn(values))
            "closed" -> SessionAnswer(SessionStatus.CLOSED)
            "disconnected" -> SessionAnswer(SessionStatus.DISCONNECTED)
            else -> SessionAnswer(SessionStatus.NO_CONNECTION)
        }
    }

    private fun titleIn(values: JSONObject): String? {
        return if (values.isNull("coverFor")) null else values.getString("coverFor").takeIf { title -> title.isNotBlank() }
    }
}
