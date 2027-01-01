package com.sladamos.scanner.organizer

import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.json.JSONObject
import org.junit.jupiter.api.Test

class TaskSentenceReaderTest {

    private val shared = File("../../home-app-web/projects/organizer/src/app/organizer/quick/task-sentences.json")
    private val taskSentenceReader = TaskSentenceReader()

    @Test
    fun readsEverySentenceTheSameWayAsTheComputer() {
        val cases = JSONObject(shared.readText()).getJSONArray("cases")
        val differences = (0 until cases.length()).map { index -> cases.getJSONObject(index) }.mapNotNull { example ->
            val now = example.getJSONObject("now")
            val moment = SentenceMoment(LocalDate.parse(now.getString("day")), now.getString("time"))
            val read = valuesOf(taskSentenceReader.read(example.getString("text"), moment))
            val expected = example.getJSONObject("sentence")
            if (SameJson().same(read, expected)) null else "${example.getString("text")}: $read instead of $expected"
        }

        assertThat(cases.length()).isGreaterThan(100)
        assertThat(differences).isEmpty()
    }

    @Test
    fun takesTheHourOfTheSentenceFromWhenItWasWritten() {
        val written = SentenceMoment(LocalDate.of(2026, 12, 17), "21:00")

        val sentence = taskSentenceReader.read("o 9 tabletki", written)

        assertThat(sentence.due).isEqualTo(SentenceDue(LocalDate.of(2026, 12, 18), "09:00"))
        assertThat(sentence.title).isEqualTo("Tabletki")
        assertThat(LocalTime.parse(sentence.due?.time)).isEqualTo(LocalTime.of(9, 0))
    }

    private fun valuesOf(sentence: TaskSentence): JSONObject {
        return JSONObject()
            .put("title", sentence.title)
            .put("due", sentence.due?.let { due -> JSONObject().put("date", due.date.toString()).put("time", due.time) } ?: JSONObject.NULL)
            .put("recurrence", sentence.recurrence?.let { recurrence -> valuesOf(recurrence) } ?: JSONObject.NULL)
            .put("reminder", sentence.reminder?.let { reminder -> valuesOf(reminder) } ?: JSONObject.NULL)
    }

    private fun valuesOf(recurrence: SentenceRecurrence): JSONObject {
        val values = JSONObject().put("kind", recurrence.kind.name).put("every", valuesOf(recurrence.every))
        return if (recurrence.quietAtNight) values.put("quietAtNight", true) else values
    }

    private fun valuesOf(reminder: SentenceReminder): JSONObject {
        return JSONObject()
            .put("before", valuesOf(reminder.before))
            .put("every", reminder.every?.let { every -> valuesOf(every) } ?: JSONObject.NULL)
    }

    private fun valuesOf(span: SentenceSpan): JSONObject = JSONObject().put("count", span.count).put("unit", span.unit.name)
}
