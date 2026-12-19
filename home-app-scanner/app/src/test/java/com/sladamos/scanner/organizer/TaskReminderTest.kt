package com.sladamos.scanner.organizer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TaskReminderTest {

    private val usualHour = LocalTime.of(8, 0)
    private val due = TaskDue(LocalDate.of(2026, 12, 20), LocalTime.of(18, 0))

    private val night = QuietHours(LocalTime.of(22, 0), LocalTime.of(8, 0))
    private val agendaSamples = AgendaSamples()

    private fun moments(taskReminder: TaskReminder, day: Int): List<LocalDateTime> {
        return taskReminder.times(due, usualHour).on(LocalDate.of(2026, 12, day), night)
    }

    private fun missed(taskReminder: TaskReminder, now: LocalDateTime): List<LocalDateTime> {
        return taskReminder.times(due, usualHour).missedUntil(now, night)
    }

    private fun at(day: Int, hour: Int, minute: Int): LocalDateTime = LocalDateTime.of(2026, 12, day, hour, minute)

    @Test
    fun remindsAtTheHourOfTheTaskOnlyOnTheDay() {
        val onTheDay = agendaSamples.once(0, PeriodUnit.DAY)
        val earlier = agendaSamples.once(2, PeriodUnit.DAY)

        assertThat(moments(onTheDay, 19)).isEmpty()
        assertThat(moments(onTheDay, 20)).containsExactly(at(20, 18, 0))
        assertThat(moments(earlier, 18)).containsExactly(at(18, 8, 0))
        assertThat(moments(earlier, 25)).isEmpty()
        assertThat(missed(earlier, at(18, 7, 59))).isEmpty()
        assertThat(missed(earlier, at(25, 9, 0))).containsExactly(at(18, 8, 0))
    }

    @Test
    fun repeatsUntilTheTaskIsDone() {
        val everyThreeDays = agendaSamples.once(1, PeriodUnit.WEEK).copy(repeat = ReminderRepeat(3, null))

        assertThat(moments(everyThreeDays, 12)).isEmpty()
        assertThat(moments(everyThreeDays, 15)).isEmpty()
        assertThat(moments(everyThreeDays, 16)).containsExactly(at(16, 8, 0))
        assertThat(missed(everyThreeDays, at(16, 7, 0))).containsExactly(at(13, 8, 0))
        assertThat(missed(everyThreeDays, at(29, 12, 0))).containsExactly(at(28, 8, 0))
    }

    @Test
    fun remindsHoursBeforeTheTaskAndRepeatsByTheClockAlsoAfterIt() {
        val everyHour = agendaSamples.byTheClock(180, 60)

        assertThat(moments(everyHour, 19)).isEmpty()
        assertThat(moments(everyHour, 20)).containsExactly(
            at(20, 15, 0),
            at(20, 16, 0),
            at(20, 17, 0),
            at(20, 18, 0),
            at(20, 19, 0),
            at(20, 20, 0),
            at(20, 21, 0),
        )
        assertThat(moments(everyHour, 21)).hasSize(14).startsWith(at(21, 8, 0)).endsWith(at(21, 21, 0))
    }

    @Test
    fun alwaysRemindsTheFirstTimeAlsoAtNight() {
        val reminder = agendaSamples.byTheClock(19 * 60, 10)

        assertThat(moments(reminder, 19)).containsExactly(at(19, 23, 0))
        assertThat(moments(reminder, 20).first()).isEqualTo(at(20, 8, 0))
        assertThat(missed(reminder, at(19, 23, 45))).containsExactly(at(19, 23, 0))
    }

    @Test
    fun missesOnlyTheFirstAndTheNewestReminderAndNoneOfTheNight() {
        val everyHalfHour = agendaSamples.byTheClock(60, 30)

        assertThat(missed(everyHalfHour, at(20, 16, 59))).isEmpty()
        assertThat(missed(everyHalfHour, at(20, 17, 10))).containsExactly(at(20, 17, 0))
        assertThat(missed(everyHalfHour, at(20, 19, 10))).containsExactly(at(20, 17, 0), at(20, 19, 0))
        assertThat(missed(everyHalfHour, at(21, 3, 0))).containsExactly(at(20, 17, 0))
        assertThat(missed(everyHalfHour, at(21, 8, 5))).containsExactly(at(20, 17, 0), at(21, 8, 0))
    }

    @Test
    fun doesNotCatchUpInTheMorningWithTheNight() {
        val oddHours = agendaSamples.byTheClock(50, 60)

        assertThat(missed(oddHours, at(21, 8, 5))).containsExactly(at(20, 17, 10))
    }

    @Test
    fun usesTheUsualHourWhenTheTaskLostItsOwn() {
        val times = agendaSamples.byTheClock(180, null).times(TaskDue(due.date, null), usualHour)

        assertThat(times.on(due.date, night)).containsExactly(at(20, 8, 0))
    }

    @Test
    fun repeatsAllNightWithoutQuietHours() {
        val everySixHours = agendaSamples.byTheClock(null, 360)

        val times = everySixHours.times(due, usualHour)

        assertThat(times.on(due.date.plusDays(1), null))
            .containsExactly(at(21, 0, 0), at(21, 6, 0), at(21, 12, 0), at(21, 18, 0))
    }
}
