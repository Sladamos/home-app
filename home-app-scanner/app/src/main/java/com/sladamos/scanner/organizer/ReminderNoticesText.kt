package com.sladamos.scanner.organizer

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class ReminderNoticesText {

    fun textOf(reminderNotices: List<ReminderNotice>): String {
        return JSONArray(reminderNotices.map { notice -> valuesOf(notice) }).toString()
    }

    fun read(text: String): List<ReminderNotice> {
        return try {
            val values = JSONArray(text)
            (0 until values.length()).map { index -> noticeOf(values.getJSONObject(index)) }
        } catch (unreadable: JSONException) {
            emptyList()
        } catch (wrongDate: DateTimeException) {
            emptyList()
        } catch (wrongKind: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun valuesOf(reminderNotice: ReminderNotice): JSONObject {
        return JSONObject()
            .put("kind", reminderNotice.kind.name)
            .put("moment", reminderNotice.moment.toString())
            .put("tasks", JSONArray(reminderNotice.tasks.map { task -> valuesOf(task) }))
            .put("round", reminderNotice.round)
    }

    private fun valuesOf(noticeTask: NoticeTask): JSONObject {
        return JSONObject()
            .put("id", noticeTask.id)
            .put("title", noticeTask.title)
            .put("date", noticeTask.due.date.toString())
            .put("time", noticeTask.due.time?.toString() ?: JSONObject.NULL)
            .put("important", noticeTask.important)
    }

    private fun noticeOf(values: JSONObject): ReminderNotice {
        val tasks = values.getJSONArray("tasks")
        return ReminderNotice(
            NoticeKind.valueOf(values.getString("kind")),
            LocalDateTime.parse(values.getString("moment")),
            (0 until tasks.length()).map { index -> taskOf(tasks.getJSONObject(index)) },
            values.optInt("round", 0),
        )
    }

    private fun taskOf(values: JSONObject): NoticeTask {
        val time = if (values.isNull("time")) null else LocalTime.parse(values.getString("time"))
        val due = TaskDue(LocalDate.parse(values.getString("date")), time)
        return NoticeTask(values.getString("id"), values.getString("title"), due, values.optBoolean("important", false))
    }
}
