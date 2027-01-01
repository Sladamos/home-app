package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseReply
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class AgendaReader {

    private val answered = 200..299
    private val missingFunction = 404
    private val disconnected = "disconnected"

    fun answerOf(databaseReply: DatabaseReply?): AgendaAnswer {
        if (databaseReply?.status == missingFunction) {
            return AgendaAnswer(AgendaStatus.OLD_ORGANIZER, null)
        }
        if (databaseReply == null || databaseReply.status !in answered) {
            return AgendaAnswer(AgendaStatus.NOT_RECEIVED, null)
        }
        return try {
            answerOf(JSONObject(databaseReply.body))
        } catch (unreadable: JSONException) {
            AgendaAnswer(AgendaStatus.NOT_RECEIVED, null)
        } catch (wrongValue: IllegalArgumentException) {
            AgendaAnswer(AgendaStatus.NOT_RECEIVED, null)
        } catch (wrongDate: DateTimeException) {
            AgendaAnswer(AgendaStatus.NOT_RECEIVED, null)
        }
    }

    private fun answerOf(json: JSONObject): AgendaAnswer {
        if (json.getString("status") == disconnected) {
            return AgendaAnswer(AgendaStatus.DISCONNECTED, null)
        }
        val agenda = Agenda(
            LocalTime.parse(json.getString("reminderHour")),
            json.optJSONObject("quietHours")?.let { quietHours -> quietHoursOf(quietHours) },
            objectsIn(json.getJSONArray("tasks")).map { task -> taskOf(task) },
            objectsIn(json.getJSONArray("doneToday")).map { done -> doneTaskOf(done) },
            objectsIn(json.getJSONArray("waiting")).map { waiting -> sentenceOf(waiting) },
        )
        return AgendaAnswer(AgendaStatus.RECEIVED, agenda)
    }

    private fun taskOf(json: JSONObject): AgendaTask {
        return AgendaTask(
            json.getString("id"),
            json.getString("title"),
            json.getString("description"),
            dateIn(json, "date")?.let { date -> TaskDue(date, timeIn(json, "time")) },
            recurrenceIn(json)?.let { recurrence -> recurrenceOf(recurrence, scheduleOf(json)) },
            json.optJSONObject("reminder")?.let { reminder -> reminderOf(reminder) },
            dateIn(json, "nextDate"),
            dateIn(json, "lastDoneOn"),
            timeIn(json, "nextTime"),
        )
    }

    private fun recurrenceIn(json: JSONObject): JSONObject? {
        return json.optJSONObject("recurrence") ?: json.optJSONObject("hourlyRecurrence")
    }

    private fun doneTaskOf(json: JSONObject): DoneTask {
        return DoneTask(json.getString("completionId"), json.getString("taskId"), json.getString("title"))
    }

    private fun sentenceOf(json: JSONObject): WaitingSentence {
        return WaitingSentence(json.getString("id"), json.getString("text"))
    }

    private fun recurrenceOf(json: JSONObject, schedule: TaskSchedule?): TaskRecurrence {
        return TaskRecurrence(RecurrenceKind.valueOf(json.getString("kind")), intervalOf(json), schedule)
    }

    private fun reminderOf(json: JSONObject): TaskReminder {
        val everyMinutes = numberIn(json, "repeatEveryMinutes")
        val everyDays = if (everyMinutes == null) numberIn(json, "repeatEveryDays") else null
        val start = ReminderStart(intervalOf(json), numberIn(json, "beforeMinutes"))
        return TaskReminder(start, ReminderRepeat(everyDays, everyMinutes), json.optBoolean("important", false))
    }

    private fun quietHoursOf(json: JSONObject): QuietHours {
        return QuietHours(LocalTime.parse(json.getString("from")), LocalTime.parse(json.getString("to")))
    }

    private fun intervalOf(json: JSONObject): TaskInterval {
        return TaskInterval(json.getInt("count"), PeriodUnit.valueOf(json.getString("unit")))
    }

    private fun scheduleOf(json: JSONObject): TaskSchedule? {
        return dateIn(json, "scheduledOn")?.let { day -> TaskSchedule(day, json.getInt("scheduledDayOfMonth")) }
    }

    private fun numberIn(json: JSONObject, name: String): Int? {
        return if (json.isNull(name)) null else json.getInt(name)
    }

    private fun dateIn(json: JSONObject, name: String): LocalDate? {
        return if (json.isNull(name)) null else LocalDate.parse(json.getString(name))
    }

    private fun timeIn(json: JSONObject, name: String): LocalTime? {
        return if (!json.has(name) || json.isNull(name)) null else LocalTime.parse(json.getString(name))
    }

    private fun objectsIn(array: JSONArray): List<JSONObject> {
        return (0 until array.length()).map { index -> array.getJSONObject(index) }
    }
}
