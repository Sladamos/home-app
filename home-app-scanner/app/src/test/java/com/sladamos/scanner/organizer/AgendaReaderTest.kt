package com.sladamos.scanner.organizer

import com.sladamos.scanner.connection.DatabaseReply
import java.time.LocalDate
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AgendaReaderTest {

    private val agendaReader = AgendaReader()
    private val rent = """
        {"id": "rent", "title": "Czynsz", "description": "konto", "date": "2026-12-20", "time": "18:00",
         "recurrence": {"kind": "FIXED", "count": 2, "unit": "MONTH"},
         "scheduledOn": "2026-12-18", "scheduledDayOfMonth": 31,
         "reminder": {"count": 3, "unit": "DAY", "repeatEveryDays": 1},
         "nextDate": "2027-02-28", "lastDoneOn": "2026-10-18"}
    """
    private val tap = """
        {"id": "tap", "title": "Kran", "description": "", "date": null, "time": null, "recurrence": null,
         "scheduledOn": null, "scheduledDayOfMonth": null, "reminder": null, "nextDate": null, "lastDoneOn": null}
    """

    private fun answer(status: Int, body: String): AgendaAnswer = agendaReader.answerOf(DatabaseReply(status, body))

    private fun agendaOf(tasks: String): String {
        return """
            {"status": "connected", "reminderHour": "08:30", "tasks": [$tasks],
             "doneToday": [{"completionId": "c1", "taskId": "t1", "title": "Książka", "date": null, "time": null}],
             "waiting": [{"id": "s1", "text": "jutro paczka"}]}
        """
    }

    @Test
    fun readsEverythingThePhoneShows() {
        val agenda = answer(200, agendaOf("$rent, $tap")).agenda

        assertThat(agenda?.reminderHour).isEqualTo(LocalTime.of(8, 30))
        assertThat(agenda?.doneToday).containsExactly(DoneTask("c1", "t1", "Książka"))
        assertThat(agenda?.waiting).containsExactly(WaitingSentence("s1", "jutro paczka"))
        assertThat(agenda?.tasks).containsExactly(
            AgendaTask(
                "rent",
                "Czynsz",
                "konto",
                TaskDue(LocalDate.of(2026, 12, 20), LocalTime.of(18, 0)),
                TaskRecurrence(
                    RecurrenceKind.FIXED,
                    TaskInterval(2, PeriodUnit.MONTH),
                    TaskSchedule(LocalDate.of(2026, 12, 18), 31),
                ),
                TaskReminder(ReminderStart(TaskInterval(3, PeriodUnit.DAY), null), ReminderRepeat(1, null)),
                LocalDate.of(2027, 2, 28),
                LocalDate.of(2026, 10, 18),
            ),
            AgendaTask("tap", "Kran", "", null, null, null, null, null),
        )
    }

    @Test
    fun readsATaskRepeatedEveryFewHoursWithItsNextHour() {
        val medicine = """
            {"id": "pills", "title": "Leki", "description": "", "date": "2026-12-28", "time": "20:00",
             "recurrence": null, "hourlyRecurrence": {"kind": "FIXED", "count": 12, "unit": "HOUR"},
             "scheduledOn": null, "scheduledDayOfMonth": null, "reminder": null,
             "nextDate": "2026-12-29", "nextTime": "08:00", "lastDoneOn": "2026-12-28"}
        """

        val task = answer(200, agendaOf(medicine)).agenda?.tasks?.single()

        assertThat(task?.recurrence).isEqualTo(TaskRecurrence(RecurrenceKind.FIXED, TaskInterval(12, PeriodUnit.HOUR), null))
        assertThat(task?.nextDate).isEqualTo(LocalDate.of(2026, 12, 29))
        assertThat(task?.nextTime).isEqualTo(LocalTime.of(8, 0))
    }

    @Test
    fun tellsWhyThereIsNoAgenda() {
        assertThat(answer(200, """{"status": "disconnected"}""").status).isEqualTo(AgendaStatus.DISCONNECTED)
        assertThat(answer(404, "").status).isEqualTo(AgendaStatus.OLD_ORGANIZER)
        assertThat(answer(500, "").status).isEqualTo(AgendaStatus.NOT_RECEIVED)
        assertThat(agendaReader.answerOf(null).status).isEqualTo(AgendaStatus.NOT_RECEIVED)
    }

    @Test
    fun doesNotBreakOnAnUnreadableReply() {
        val replies = listOf(
            "",
            "[]",
            """{"status": "connected"}""",
            agendaOf(tap.replace(""""date": null""", """"date": "soon"""")),
            agendaOf(rent.replace("MONTH", "AGE")),
        )

        assertThat(replies.map { reply -> answer(200, reply).status }).containsOnly(AgendaStatus.NOT_RECEIVED)
    }

    @Test
    fun readsRemindersByTheClockAndQuietHours() {
        val reminder = """"reminder": {"count": 0, "unit": "DAY", "beforeMinutes": 180,
            "repeatEveryDays": 1, "repeatEveryMinutes": 60}"""
        val hourly = tap.replace(""""reminder": null""", reminder)
        val body = agendaOf(hourly)
            .replace(""""tasks":""", """"quietHours": {"from": "22:00", "to": "08:00"}, "tasks":""")

        val agenda = answer(200, body).agenda

        assertThat(agenda?.quietHours).isEqualTo(QuietHours(LocalTime.of(22, 0), LocalTime.of(8, 0)))
        assertThat(agenda?.tasks?.single()?.reminder).isEqualTo(
            TaskReminder(ReminderStart(TaskInterval(0, PeriodUnit.DAY), 180), ReminderRepeat(null, 60)),
        )
    }

    @Test
    fun readsAnImportantReminderAndTakesOneFromAnOlderOrganizerAsOrdinary() {
        val noReminder = """"reminder": null"""
        val important = tap.replace(noReminder, """"reminder": {"count": 0, "unit": "DAY", "important": true}""")
        val older = tap.replace(noReminder, """"reminder": {"count": 0, "unit": "DAY"}""")

        assertThat(answer(200, agendaOf(important)).agenda?.tasks?.single()?.reminder?.important).isTrue()
        assertThat(answer(200, agendaOf(older)).agenda?.tasks?.single()?.reminder?.important).isFalse()
    }

    @Test
    fun hasNoQuietHoursWhenTheyAreOffOrTheOrganizerIsOlder() {
        val off = agendaOf(tap).replace(""""tasks":""", """"quietHours": null, "tasks":""")

        assertThat(answer(200, off).agenda?.quietHours).isNull()
        assertThat(answer(200, agendaOf(tap)).agenda?.quietHours).isNull()
    }
}
