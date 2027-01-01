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
    private val importantRinging = PlayedImportantRinging()
    private val reminderBook = ReminderBook(
        reminderStore,
        reminderAlarms,
        ReminderSignals(reminderNotifications, importantRinging),
    )

    private fun at(hour: Int): LocalDateTime = today.atTime(hour, 0)

    private fun plannedAgain(): List<String> {
        return reminderStore.planned.filter { notice -> notice.round > 0 }.map { notice -> notice.key }
    }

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

        reminderBook.ring("parcel@2026-12-18T08:00", at(8))
        reminderBook.ring("parcel@2026-12-18T08:00", at(8))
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
        reminderBook.ring("dentist@2026-12-19T08:00", at(8).plusDays(1))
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

    @Test
    fun ringsAnImportantReminderAgainEveryFiveMinutesAtMostThreeTimesWithoutAnAnswer() {
        val pills = agendaSamples.important("pills", 0)
        reminderBook.follow(agendaSamples.agenda(pills), at(7))

        reminderBook.ring("pills@2026-12-18T08:00", at(8))
        assertThat(reminderAlarms.waiting).contains("pills@2026-12-18T08:05!1")
        reminderBook.ring("pills@2026-12-18T08:05!1", at(8).plusMinutes(5))
        reminderBook.ring("pills@2026-12-18T08:10!2", at(8).plusMinutes(10))
        reminderBook.ring("pills@2026-12-18T08:15!3", at(8).plusMinutes(15))

        assertThat(shownTasks()).containsExactly(listOf("pills"), listOf("pills"), listOf("pills"), listOf("pills"))
        assertThat(reminderNotifications.shown.map { notice -> notice.round }).containsExactly(0, 1, 2, 3)
        assertThat(plannedAgain()).isEmpty()
    }

    @Test
    fun doesNotRingAgainOnceTheImportantNoticeWasOpenedOrSwipedAway() {
        reminderBook.follow(agendaSamples.agenda(agendaSamples.important("pills", 0)), at(7))
        reminderBook.ring("pills@2026-12-18T08:00", at(8))

        reminderNotifications.dismissed += "pills"
        reminderBook.ring("pills@2026-12-18T08:05!1", at(8).plusMinutes(5))

        assertThat(reminderNotifications.shown).hasSize(1)
        assertThat(reminderAlarms.waiting).doesNotContain("pills@2026-12-18T08:10!2")
    }

    @Test
    fun anAnswerInTheNotificationStopsTheImportantOneFromRingingAgain() {
        reminderBook.follow(agendaSamples.agenda(agendaSamples.important("pills", 0)), at(7))
        reminderBook.ring("pills@2026-12-18T08:00", at(8))

        reminderBook.answered("pills")

        assertThat(reminderAlarms.waiting).doesNotContain("pills@2026-12-18T08:05!1")
    }

    @Test
    fun keepsRingingAgainAfterTheNextReadingButNotForAFinishedTask() {
        val pills = agendaSamples.important("pills", 0)
        reminderBook.follow(agendaSamples.agenda(pills), at(7))
        reminderBook.ring("pills@2026-12-18T08:00", at(8))

        reminderBook.follow(agendaSamples.agenda(pills), at(8).plusMinutes(2))
        assertThat(reminderAlarms.waiting).contains("pills@2026-12-18T08:05!1")

        reminderBook.follow(agendaSamples.agenda(), at(8).plusMinutes(3))
        assertThat(plannedAgain()).isEmpty()
        assertThat(reminderAlarms.waiting).doesNotContain("pills@2026-12-18T08:05!1")
    }

    @Test
    fun ringsAgainAfterAMissedImportantReminderCountingFromWhenItWasShown() {
        reminderBook.follow(agendaSamples.agenda(agendaSamples.important("pills", 0)), at(9))

        assertThat(shownTasks()).containsExactly(listOf("pills"))
        assertThat(reminderAlarms.waiting).contains("pills@2026-12-18T09:05!1")
    }

    @Test
    fun doesNotRingAnOrdinaryReminderAgain() {
        reminderBook.follow(agendaSamples.agenda(parcel), at(7))

        reminderBook.ring("parcel@2026-12-18T08:00", at(8))

        assertThat(plannedAgain()).isEmpty()
    }

    @Test
    fun showsAMissedImportantReminderOnItsOwnSoThatItRings() {
        val night = QuietHours(LocalTime.of(22, 0), LocalTime.of(8, 0))
        val everyHour = agendaSamples.byTheClock(null, 60).copy(important = true)
        val food = agendaSamples.task("food", -1).copy(due = TaskDue(today.minusDays(1), LocalTime.of(20, 0)), reminder = everyHour)
        val agenda = agendaSamples.agenda(food, parcel, dentist.copy(due = TaskDue(today, null))).copy(quietHours = night)

        reminderBook.follow(agenda, at(9).plusMinutes(30))

        val ringing = reminderNotifications.shown.filter { notice -> notice.ringsAgain() }
        assertThat(ringing.map { notice -> notice.tasks.map { task -> task.id } }).containsExactly(listOf("food"))
        assertThat(shownTasks().flatten()).containsExactlyInAnyOrder("food", "parcel", "dentist")
        assertThat(reminderAlarms.waiting).contains("food@2026-12-18T09:35!1")
    }

    @Test
    fun ringsAnOverdueImportantTaskOnItsOwnAtTheUsualHour() {
        val pills = agendaSamples.task("pills", -2).copy(reminder = agendaSamples.once(3, PeriodUnit.DAY).copy(important = true))
        val letter = agendaSamples.task("letter", -1)
        val bills = agendaSamples.task("bills", -3)
        reminderBook.follow(agendaSamples.agenda(pills, letter, bills), at(7))

        reminderBook.ring("pills@2026-12-18T08:00", at(8))
        reminderBook.ring("OVERDUE@2026-12-18", at(8))

        assertThat(reminderNotifications.shown.filter { notice -> notice.ringsAgain() }.map { notice -> notice.tasks.map { task -> task.id } })
            .containsExactly(listOf("pills"))
        assertThat(reminderNotifications.shown.filter { notice -> notice.kind == NoticeKind.OVERDUE }.map { notice -> notice.tasks.map { task -> task.id } })
            .containsExactly(listOf("letter", "bills"))
    }

    @Test
    fun ringsTheAlarmSoundEveryTimeAnImportantReminderIsShown() {
        reminderBook.follow(agendaSamples.agenda(agendaSamples.important("pills", 0), parcel), at(7))

        reminderBook.ring("pills@2026-12-18T08:00", at(8))
        reminderBook.ring("parcel@2026-12-18T08:00", at(8))
        reminderBook.ring("pills@2026-12-18T08:05!1", at(8).plusMinutes(5))

        assertThat(importantRinging.rung).containsExactly("pills", "pills")
    }

    @Test
    fun stopsRingingWhenTheImportantReminderIsAnswered() {
        reminderBook.follow(agendaSamples.agenda(agendaSamples.important("pills", 0)), at(7))
        reminderBook.ring("pills@2026-12-18T08:00", at(8))

        reminderBook.answered("pills")

        assertThat(importantRinging.ringing).isFalse()
    }

    @Test
    fun doesNotRingForAnOrdinaryReminder() {
        reminderBook.follow(agendaSamples.agenda(parcel), at(7))

        reminderBook.ring("parcel@2026-12-18T08:00", at(8))

        assertThat(importantRinging.rung).isEmpty()
    }
}
