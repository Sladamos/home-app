package com.sladamos.scanner.organizer

import java.time.LocalDateTime
import org.assertj.core.api.Assertions.assertThat
import org.json.JSONObject
import org.junit.jupiter.api.Test

class PhoneTaskPlansTest {

    private val writtenAt = LocalDateTime.of(2026, 12, 17, 10, 0)
    private val phoneTaskPlans = PhoneTaskPlans(TaskSentenceReader())

    private fun sentence(text: String, description: String = ""): WrittenSentence {
        return WrittenSentence("t1", "https://abc.supabase.co", text, description, writtenAt)
    }

    private fun planOf(text: String, description: String = ""): JSONObject {
        val operation = phoneTaskPlans.operationOf(sentence(text, description))
        assertThat(operation.function).isEqualTo("plan_phone_task")
        assertThat(operation.arguments["task_id"]).isEqualTo("t1")
        assertThat(operation.arguments["task_text"]).isEqualTo(text)
        assertThat(operation.arguments["task_description"]).isEqualTo(description)
        assertThat(operation.arguments["written_at"]).isEqualTo(writtenAt.toString())
        return JSONObject(operation.arguments["task_plan"] as String)
    }

    @Test
    fun plansATaskWithItsDayHourAndAReminderByTheClock() {
        val plan = planOf("jutro 18 odebrać paczkę przypomnij 3h wcześniej, potem co 10 minut")

        assertThat(SameJson().same(plan, JSONObject(
            """{"title": "Odebrać paczkę", "description": "", "dueDate": "2026-12-18", "dueTime": "18:00",
                "recurrence": "NONE", "everyCount": null, "everyUnit": null, "quietAtNight": false,
                "reminder": {"beforeCount": 0, "beforeUnit": "DAY", "beforeMinutes": 180,
                    "repeatEveryDays": null, "repeatEveryMinutes": 10}}""",
        ))).withFailMessage(plan.toString()).isTrue()
    }

    @Test
    fun plansARecurrenceAndARepeatByDays() {
        val plan = planOf("prąd co 2 miesiące 15 przypomnij 2 dni wcześniej codziennie")

        assertThat(plan.getString("recurrence")).isEqualTo("FIXED")
        assertThat(plan.getInt("everyCount")).isEqualTo(2)
        assertThat(plan.getString("everyUnit")).isEqualTo("MONTH")
        assertThat(plan.getString("dueDate")).isEqualTo("2027-01-15")
        assertThat(plan.isNull("dueTime")).isTrue()
        val reminder = plan.getJSONObject("reminder")
        assertThat(reminder.getInt("beforeCount")).isEqualTo(2)
        assertThat(reminder.getString("beforeUnit")).isEqualTo("DAY")
        assertThat(reminder.getInt("repeatEveryDays")).isEqualTo(1)
    }

    @Test
    fun keepsTheNightAndAnUndatedTaskWithoutAReminder() {
        assertThat(planOf("krople co 3 godziny nie w nocy").getBoolean("quietAtNight")).isTrue()
        val undated = planOf("oddać książkę")
        assertThat(undated.isNull("dueDate")).isTrue()
        assertThat(undated.isNull("reminder")).isTrue()
    }

    @Test
    fun keepsAWholeLongSentenceInTheDescriptionNextToTheWrittenOne() {
        val long = "jutro " + "a".repeat(250)

        val plan = planOf(long, "Kod 1234")

        assertThat(plan.getString("title")).hasSize(200)
        assertThat(plan.getString("description")).isEqualTo(long + "\n\nKod 1234")
        assertThat(planOf("jutro basen", "Czepek").getString("description")).isEqualTo("Czepek")
    }

    @Test
    fun leavesASentenceWithoutATitleToBeCheckedOnTheComputer() {
        val operation = phoneTaskPlans.operationOf(sentence("remind me every 2 hours"))

        assertThat(operation.function).isEqualTo("write_phone_task")
        assertThat(operation.arguments).doesNotContainKey("task_plan")
    }

    @Test
    fun sendsTheSentenceToBeCheckedToAnOlderOrganizer() {
        val older = phoneTaskPlans.toBeChecked(sentence("jutro basen"))

        assertThat(older.function).isEqualTo("put_phone_task")
        assertThat(phoneTaskPlans.toBeChecked(sentence("jutro basen", "Czepek")).function).isEqualTo("write_phone_task")
    }
}
