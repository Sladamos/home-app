package com.sladamos.scanner.finance

import com.sladamos.scanner.connection.DatabaseReply
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class WaitingExpensesReader {

    private val answered = 200..299

    fun expensesOf(databaseReply: DatabaseReply?): List<WaitingExpense>? {
        if (databaseReply == null || databaseReply.status !in answered) {
            return null
        }
        return try {
            val array = JSONArray(databaseReply.body)
            (0 until array.length()).map { index -> expenseOf(array.getJSONObject(index)) }
        } catch (_: JSONException) {
            null
        } catch (_: java.time.format.DateTimeParseException) {
            null
        }
    }

    private fun expenseOf(json: JSONObject): WaitingExpense {
        val writtenOn = LocalDate.parse(json.getString("writtenOn"))
        return WaitingExpense(json.getString("id"), json.getString("text"), writtenOn)
    }
}
