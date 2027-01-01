package com.sladamos.scanner.organizer

import org.json.JSONObject

/**
 * Turns a sentence written on the phone into a task planned at once. A sentence without a title, or one the
 * organizer cannot plan, waits to be checked on the computer.
 */
class PhoneTaskPlans(private val taskSentenceReader: TaskSentenceReader) {

    private val longestTitle = 200
    private val minutesInHour = 60

    fun operationOf(writtenSentence: WrittenSentence): TaskOperation {
        val written = writtenSentence.writtenAt
        val moment = SentenceMoment(written.toLocalDate(), written.toLocalTime().toString().take(5))
        val sentence = taskSentenceReader.read(writtenSentence.text, moment)
        if (sentence.title.isEmpty()) {
            return TaskOperation("write_phone_task", sentenceArguments(writtenSentence))
        }
        val plan = planOf(sentence, descriptionOf(writtenSentence))
        return TaskOperation("plan_phone_task", sentenceArguments(writtenSentence) + ("task_plan" to plan.toString()))
    }

    fun toBeChecked(writtenSentence: WrittenSentence): TaskOperation {
        if (writtenSentence.description.isEmpty()) {
            return TaskOperation("put_phone_task", sentenceArguments(writtenSentence) - "task_description")
        }
        return TaskOperation("write_phone_task", sentenceArguments(writtenSentence))
    }

    private fun sentenceArguments(writtenSentence: WrittenSentence): Map<String, Any?> {
        return mapOf(
            "task_id" to writtenSentence.id,
            "task_text" to writtenSentence.text,
            "task_description" to writtenSentence.description,
            "written_at" to writtenSentence.writtenAt.toString(),
        )
    }

    private fun descriptionOf(writtenSentence: WrittenSentence): String {
        val kept = if (writtenSentence.text.length > longestTitle) listOf(writtenSentence.text) else emptyList()
        return (kept + writtenSentence.description).joinToString("\n\n").trim()
    }

    private fun planOf(sentence: TaskSentence, description: String): JSONObject {
        val recurrence = sentence.recurrence
        return JSONObject()
            .put("title", sentence.title)
            .put("description", description)
            .put("dueDate", sentence.due?.date?.toString() ?: JSONObject.NULL)
            .put("dueTime", sentence.due?.time?.ifEmpty { null } ?: JSONObject.NULL)
            .put("recurrence", recurrence?.kind?.name ?: "NONE")
            .put("everyCount", recurrence?.every?.count ?: JSONObject.NULL)
            .put("everyUnit", recurrence?.every?.unit?.name ?: JSONObject.NULL)
            .put("quietAtNight", recurrence?.quietAtNight == true)
            .put("reminder", sentence.reminder?.let { reminder -> reminderOf(reminder) } ?: JSONObject.NULL)
    }

    private fun reminderOf(reminder: SentenceReminder): JSONObject {
        val before = reminder.before
        val values = if (before.unit.countsClock()) {
            JSONObject().put("beforeCount", 0).put("beforeUnit", "DAY").put("beforeMinutes", minutesOf(before))
        } else {
            JSONObject().put("beforeCount", before.count).put("beforeUnit", before.unit.name)
                .put("beforeMinutes", JSONObject.NULL)
        }
        val every = reminder.every
        val clock = every != null && every.unit.countsClock()
        return values
            .put("repeatEveryDays", if (every != null && !clock) every.count else JSONObject.NULL)
            .put("repeatEveryMinutes", if (every != null && clock) minutesOf(every) else JSONObject.NULL)
    }

    private fun minutesOf(span: SentenceSpan): Int {
        return if (span.unit == SentenceUnit.HOUR) span.count * minutesInHour else span.count
    }
}
