package com.sladamos.scanner.finance

import java.time.DateTimeException
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class WrittenExpensesText {

    fun textOf(writtenExpenses: List<WrittenExpense>): String {
        return JSONArray(writtenExpenses.map { writtenExpense -> valuesOf(writtenExpense) }).toString()
    }

    fun read(text: String): List<WrittenExpense> {
        return try {
            val values = JSONArray(text)
            (0 until values.length()).mapNotNull { index -> expenseOf(values.getJSONObject(index)) }
        } catch (unreadable: JSONException) {
            emptyList()
        }
    }

    private fun valuesOf(writtenExpense: WrittenExpense): JSONObject {
        return JSONObject()
            .put("id", writtenExpense.id)
            .put("url", writtenExpense.projectUrl)
            .put("text", writtenExpense.text)
            .put("writtenOn", writtenExpense.writtenOn.toString())
            .put("sent", writtenExpense.sent)
    }

    private fun expenseOf(values: JSONObject): WrittenExpense? {
        return try {
            WrittenExpense(
                values.getString("id"),
                values.getString("url"),
                values.getString("text"),
                LocalDate.parse(values.getString("writtenOn")),
                values.getBoolean("sent"),
            )
        } catch (unreadable: JSONException) {
            null
        } catch (wrongDate: DateTimeException) {
            null
        }
    }
}
