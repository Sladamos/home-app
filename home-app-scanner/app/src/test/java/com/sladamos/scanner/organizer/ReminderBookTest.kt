package com.sladamos.scanner.organizer

import java.time.LocalDateTime
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReminderBookTest {

    private val agendaSamples = AgendaSamples()
    private val today = agendaSamples.today
    private val parcel = agendaSamples.reminded("parcel", 0)
    private val dentist = agendaSamples.reminded("dentist", 1)
    private val reminderStore = InMemoryReminderStore()
    private val reminderAlarms = PlayedReminderAlarms()
    private val reminderNotifications = PlayedReminderNotifications()
    private val reminderBook = ReminderBook(reminderStore, reminderAlarms, reminderNotifications)

    private fun at(hour: Int): LocalDateTime = today.atTime(hour, 0)

    private fun shownTasks(): List<List<String>> {
        return reminderNotifications.shown.map { notice -> notice.tasks.map { task -> task.id } }
    }

    @Test
    fun setsAlarmsAndForgetsThoseOfTasksThatAreGone() {
        reminderBook.follow(agendaSamples.agenda(dentist), at(7))
        assertThat(reminderAlarms.waiting).contains("dentist@2026-12-19T08:00")

        reminderBook.follow(agendaSamples.agenda(), at(7))

        assertThat(reminderAlarms.waiting).isEmpty()
        assertThat(reminderNotifications.shown).isEmpty()
    }

    @Test
    fun ringsOnceAndIsNotShownAgainByTheNextReading() {
        val agenda = agendaSamples.agenda(parcel)
        reminderBook.follow(agenda, at(7))

        reminderBook.ring("parcel@2026-12-18T08:00")
        reminderBook.ring("parcel@2026-12-18T08:00")
        reminderBook.follow(agenda, at(9))

        assertThat(shownTasks()).containsExactly(listOf("parcel"))
        assertThat(reminderNotifications.shown.single().kind).isEqualTo(NoticeKind.TASK)
    }

    @Test
    fun showsEverythingMissedInOneNoticeOnlyOnce() {
        val agenda = agendaSamples.agenda(agendaSamples.task("late", -2), parcel, dentist)

        reminderBook.follow(agenda, at(9))
        reminderBook.follow(agenda, at(10))

        assertThat(shownTasks()).containsExactly(listOf("parcel", "late"))
        assertThat(reminderNotifications.shown.single().kind).isEqualTo(NoticeKind.MANY)
    }

    @Test
    fun showsWhatWasMissedOnceNotificationsAreAllowed() {
        val agenda = agendaSamples.agenda(parcel)
        reminderNotifications.permitted = false
        reminderBook.follow(agenda, at(9))
        assertThat(reminderNotifications.shown).isEmpty()

        reminderNotifications.permitted = true
        reminderBook.follow(agenda, at(10))

        assertThat(shownTasks()).containsExactly(listOf("parcel"))
    }

    @Test
    fun remindsAgainWhenTheTaskGetsANewDate() {
        reminderBook.follow(agendaSamples.agenda(parcel), at(9))
        val moved = agendaSamples.agenda(agendaSamples.reminded("parcel", 1))
        reminderBook.follow(moved, at(10))

        reminderBook.follow(moved, at(9).plusDays(1))

        assertThat(shownTasks()).containsExactly(listOf("parcel"), listOf("parcel"))
    }

    @Test
    fun setsTheSameAlarmsAfterTheSystemForgotThem() {
        reminderBook.follow(agendaSamples.agenda(dentist), at(7))
        val before = reminderAlarms.waiting.toSet()
        reminderAlarms.waiting.clear()

        reminderBook.setAgain()

        assertThat(reminderAlarms.waiting).isEqualTo(before)
    }

    @Test
    fun doesNotRemindAboutATaskAnsweredInTheNotificationBeforeItIsSent() {
        val agenda = agendaSamples.agenda(agendaSamples.task("late", -2), agendaSamples.task("power", -1), dentist)
        reminderBook.follow(agenda, at(7))

        reminderBook.answered("late")
        reminderBook.answered("dentist")

        assertThat(reminderStore.planned.flatMap { notice -> notice.tasks }.map { task -> task.id })
            .containsOnly("power")
        assertThat(reminderNotifications.leftOut).containsExactly("late", "dentist")
        assertThat(reminderAlarms.waiting).containsExactlyInAnyOrder(
            "OVERDUE@2026-12-18",
            "OVERDUE@2026-12-19",
            "OVERDUE@2026-12-20",
        )
    }

    @Test
    fun forgetsEverythingWhenRemindersAreSwitchedOff() {
        reminderBook.follow(agendaSamples.agenda(parcel, dentist), at(9))

        reminderBook.forget()

        assertThat(reminderAlarms.waiting).isEmpty()
        assertThat(reminderStore.planned).isEmpty()
        assertThat(reminderNotifications.kept).isEmpty()
        reminderBook.ring("dentist@2026-12-19T08:00")
        assertThat(reminderNotifications.shown).hasSize(1)
    }

    @Test
    fun remindsAgainByTheClockOnlyAboutTheNewestTime() {
        val agenda = agendaSamples.agenda(parcel.copy(reminder = agendaSamples.byTheClock(null, 60)))

        reminderBook.follow(agenda, today.atTime(10, 10))
        reminderBook.follow(agenda, today.atTime(10, 50))
        reminderBook.follow(agenda, today.atTime(11, 5))

        assertThat(shownTasks()).containsExactly(listOf("parcel"), listOf("parcel"))
        assertThat(reminderNotifications.shown.map { notice -> notice.moment.hour }).containsExactly(10, 11)
        assertThat(reminderNotifications.shown.map { notice -> notice.kind }).containsOnly(NoticeKind.TASK)
    }

    @Test
    fun isSilentAtNightAndDoesNotCatchUpInTheMorning() {
        val night = QuietHours(LocalTime.of(22, 0), LocalTime.of(8, 0))
        val everyHour = parcel.copy(
            due = TaskDue(today, LocalTime.of(19, 30)),
            reminder = agendaSamples.byTheClock(null, 60),
        )
        val agenda = agendaSamples.agenda(everyHour).copy(quietHours = night)
        reminderBook.follow(agenda, today.atTime(21, 40))
        val evening = reminderNotifications.shown.size

        reminderBook.follow(agenda, today.atTime(23, 0))
        reminderBook.follow(agenda, today.plusDays(1).atTime(3, 0))
        reminderBook.follow(agenda, today.plusDays(1).atTime(8, 10))
        assertThat(reminderNotifications.shown).hasSize(evening)

        reminderBook.follow(agenda, today.plusDays(1).atTime(8, 40))
        assertThat(reminderNotifications.shown).hasSize(evening + 1)
    }

    @Test
    fun doesNotShowAnOldReminderAgainAfterAReadingAtNight() {
        val gift = agendaSamples.task("gift", 5).copy(reminder = agendaSamples.once(5, PeriodUnit.DAY))
        val agenda = agendaSamples.agenda(gift)

        reminderBook.follow(agenda, at(9))
        reminderBook.follow(agenda, at(3).plusDays(1))
        reminderBook.follow(agenda, at(9).plusDays(1))

        assertThat(shownTasks()).containsExactly(listOf("gift"))
    }
}
