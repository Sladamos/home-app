package com.sladamos.scanner.organizer

import java.time.DateTimeException
import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class WrittenSentencesText {

    fun textOf(writtenSentences: List<WrittenSentence>): String {
        return JSONArray(writtenSentences.map { writtenSentence -> valuesOf(writtenSentence) }).toString()
    }

    fun read(text: String): List<WrittenSentence> {
        return try {
            val values = JSONArray(text)
            (0 until values.length()).mapNotNull { index -> sentenceOf(values.getJSONObject(index)) }
        } catch (unreadable: JSONException) {
            emptyList()
        }
    }

    private fun valuesOf(writtenSentence: WrittenSentence): JSONObject {
        return JSONObject()
            .put("id", writtenSentence.id)
            .put("url", writtenSentence.projectUrl)
            .put("text", writtenSentence.text)
            .put("description", writtenSentence.description)
            .put("writtenAt", writtenSentence.writtenAt.toString())
    }

    private fun sentenceOf(values: JSONObject): WrittenSentence? {
        return try {
            WrittenSentence(
                values.getString("id"),
                values.getString("url"),
                values.getString("text"),
                values.optString("description"),
                LocalDateTime.parse(values.getString("writtenAt")),
            )
        } catch (unreadable: JSONException) {
            null
        } catch (wrongDate: DateTimeException) {
            null
        }
    }
}
