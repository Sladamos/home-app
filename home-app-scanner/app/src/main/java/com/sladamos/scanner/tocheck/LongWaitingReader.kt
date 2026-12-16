package com.sladamos.scanner.tocheck

import com.sladamos.scanner.connection.DatabaseReply
import org.json.JSONException
import org.json.JSONObject

class LongWaitingReader {

    private val answered = 200..299

    fun financeOf(databaseReply: DatabaseReply?): FinanceLongWaiting? {
        val json = jsonOf(databaseReply) ?: return null
        val phoneExpenses = countOf(json, "phoneExpenses") ?: return null
        val recurringMonths = countOf(json, "recurringMonths") ?: return null
        return FinanceLongWaiting(phoneExpenses, recurringMonths)
    }

    fun booksOf(databaseReply: DatabaseReply?): Int? {
        val json = jsonOf(databaseReply) ?: return null
        return countOf(json, "books")
    }

    private fun jsonOf(databaseReply: DatabaseReply?): JSONObject? {
        if (databaseReply == null || databaseReply.status !in answered) {
            return null
        }
        return try {
            JSONObject(databaseReply.body)
        } catch (_: JSONException) {
            null
        }
    }

    private fun countOf(json: JSONObject, name: String): Int? {
        val value = json.opt(name)
        return if (value is Int && value >= 0) value else null
    }
}
