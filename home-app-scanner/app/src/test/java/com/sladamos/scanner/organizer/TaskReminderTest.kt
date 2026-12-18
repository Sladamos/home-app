package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TaskReminderTest {

    private val usualHour = LocalTime.of(8, 0)
    private val due = TaskDue(LocalDate.of(2026, 12, 20), LocalTime.of(18, 0))

    private fun moment(taskReminder: TaskReminder, day: Int): LocalDateTime? {
        return taskReminder.latestMoment(LocalDate.of(2026, 12, day), due, usualHour)
    }

    @Test
    fun remindsAtTheHourOfTheTaskOnlyOnTheDay() {
        val onTheDay = TaskReminder(TaskInterval(0, PeriodUnit.DAY), null)
        val earlier = TaskReminder(TaskInterval(2, PeriodUnit.DAY), null)

        assertThat(moment(onTheDay, 19)).isNull()
        assertThat(moment(onTheDay, 20)).isEqualTo(LocalDateTime.of(2026, 12, 20, 18, 0))
        assertThat(moment(earlier, 18)).isEqualTo(LocalDateTime.of(2026, 12, 18, 8, 0))
        assertThat(moment(earlier, 25)).isEqualTo(LocalDateTime.of(2026, 12, 18, 8, 0))
    }

    @Test
    fun repeatsUntilTheTaskIsDone() {
        val everyThreeDays = TaskReminder(TaskInterval(1, PeriodUnit.WEEK), 3)

        assertThat(moment(everyThreeDays, 12)).isNull()
        assertThat(moment(everyThreeDays, 15)).isEqualTo(LocalDateTime.of(2026, 12, 13, 8, 0))
        assertThat(moment(everyThreeDays, 16)).isEqualTo(LocalDateTime.of(2026, 12, 16, 8, 0))
        assertThat(moment(everyThreeDays, 28)).isEqualTo(LocalDateTime.of(2026, 12, 28, 8, 0))
    }
}
