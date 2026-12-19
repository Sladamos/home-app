package com.sladamos.scanner.organizer

import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TaskOperationsTest {

    private val agendaSamples = AgendaSamples()
    private val today = agendaSamples.today
    private val rent = agendaSamples.monthly("rent", -2)
    private val seenRent = SeenTask("rent", today.minusDays(2))
    private val taskOperations = TaskOperations({ today }, { "new-id" })

    @Test
    fun finishesWithTheDateThePhoneSaw() {
        val finish = taskOperations.finish(seenRent)

        assertThat(finish.function).isEqualTo("complete_phone_task")
        assertThat(finish.arguments).containsExactlyInAnyOrderEntriesOf(
            mapOf(
                "completion_id" to "new-id",
                "task_id" to "rent",
                "seen_date" to "2026-12-16",
                "done_on" to "2026-12-18",
                "next_choice" to "SCHEDULE",
                "next_date" to null,
            ),
        )
        assertThat(taskOperations.undoOf(finish)).isEqualTo(taskOperations.undoCompletion("new-id"))
    }

    @Test
    fun tellsWhatToDoWithTheNextDate() {
        val chosen = taskOperations.finishUntil(seenRent, today.plusDays(5)).arguments
        val undated = taskOperations.finishWithoutDate(seenRent).arguments

        assertThat(chosen).containsEntry("next_choice", "CHOSEN").containsEntry("next_date", "2026-12-23")
        assertThat(undated).containsEntry("next_choice", "UNDATED").containsEntry("next_date", null)
    }

    @Test
    fun movesToTomorrowOnlyOnce() {
        val arguments = taskOperations.moveToTomorrow(seenRent).arguments

        assertThat(arguments).containsEntry("new_date", "2026-12-19").containsEntry("whole_schedule", false)
    }

    @Test
    fun usesTheOlderFunctionWhenTheHourStaysTheSame() {
        val newDue = TaskDue(today, null)

        assertThat(taskOperations.reschedule(rent, newDue, true)).isEqualTo(taskOperations.move(seenRent, today, true))
        assertThat(taskOperations.undoReschedule(rent, newDue)).isEqualTo(taskOperations.undoMove(rent, today))
    }

    @Test
    fun changesTheHourAndRemembersTheOldOne() {
        val atSix = TaskDue(today, LocalTime.of(18, 0))
        val change = taskOperations.reschedule(rent, atSix, false)
        val undo = taskOperations.undoReschedule(rent, atSix)

        assertThat(change.function).isEqualTo("reschedule_phone_task")
        assertThat(change.arguments)
            .containsEntry("seen_date", "2026-12-16")
            .containsEntry("seen_time", null)
            .containsEntry("new_date", "2026-12-18")
            .containsEntry("new_time", "18:00")
        assertThat(undo.function).isEqualTo("undo_phone_reschedule")
        assertThat(undo.arguments)
            .containsEntry("seen_time", "18:00")
            .containsEntry("old_time", null)
            .containsEntry("old_scheduled_on", "2026-12-16")
    }

    @Test
    fun undoingAMoveRestoresTheOldDateAndSchedule() {
        val undoRent = taskOperations.undoMove(rent, today).arguments
        val undoTap = taskOperations.undoMove(agendaSamples.undated("tap"), today).arguments

        assertThat(undoRent)
            .containsEntry("seen_date", "2026-12-18")
            .containsEntry("old_date", "2026-12-16")
            .containsEntry("old_scheduled_on", "2026-12-16")
            .containsEntry("old_day_of_month", 16)
        assertThat(undoTap)
            .containsEntry("old_date", null)
            .containsEntry("old_scheduled_on", null)
            .containsEntry("old_day_of_month", null)
    }
}
