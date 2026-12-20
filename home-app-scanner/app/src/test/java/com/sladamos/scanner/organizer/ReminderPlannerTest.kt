package com.sladamos.scanner.organizer

import java.time.LocalDateTime
import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReminderPlannerTest {

    private val agendaSamples = AgendaSamples()
    private val today = agendaSamples.today
    private val reminderPlanner = ReminderPlanner()
    private val late = agendaSamples.task("late", -3)

    private fun at(hour: Int): LocalDateTime = today.atTime(hour, 0)

    private fun summaries(notices: List<ReminderNotice>): List<String> {
        return notices.map { notice -> "${notice.moment} ${notice.tasks.joinToString(",") { task -> task.id }}" }
    }

    @Test
    fun plansTodayAndTheNextTwoDays() {
        val evening = agendaSamples.reminded("evening", 0)
        val agenda = agendaSamples.agenda(
            evening.copy(due = TaskDue(today, LocalTime.of(18, 0))),
            agendaSamples.reminded("tomorrow", 1),
            agendaSamples.reminded("later", 3),
            agendaSamples.task("quiet", 1),
            agendaSamples.undated("tap"),
        )

        assertThat(summaries(reminderPlanner.coming(agenda, at(8)))).containsExactly(
            "2026-12-18T18:00 evening",
            "2026-12-19T08:00 tomorrow",
            "2026-12-19T08:00 evening",
            "2026-12-20T08:00 evening,tomorrow,quiet",
        )
    }

    @Test
    fun gathersOverdueTasksInOneNoticeADay() {
        val agenda = agendaSamples.agenda(late, agendaSamples.task("later", -1))

        val coming = reminderPlanner.coming(agenda, at(7))

        assertThat(summaries(coming).first()).isEqualTo("2026-12-18T08:00 late,later")
        assertThat(coming).hasSize(3)
        assertThat(coming.map { notice -> notice.kind }).containsOnly(NoticeKind.OVERDUE)
    }

    @Test
    fun doesNotRepeatInTheSummaryATaskThatRemindsByItself() {
        val daily = late.copy(reminder = agendaSamples.once(0, PeriodUnit.DAY).copy(repeat = ReminderRepeat(1, null)))

        val coming = reminderPlanner.coming(agendaSamples.agenda(daily), at(7))

        assertThat(coming.map { notice -> notice.kind }).containsOnly(NoticeKind.TASK)
    }

    @Test
    fun findsWhatShouldHaveBeenShownAlready() {
        val parcel = agendaSamples.reminded("parcel", 0)
        val gift = agendaSamples.task("gift", 2).copy(reminder = agendaSamples.once(1, PeriodUnit.WEEK))
        val agenda = agendaSamples.agenda(late, parcel, gift, agendaSamples.reminded("tomorrow", 1))

        assertThat(reminderPlanner.missed(agenda, at(7))).isEmpty()
        assertThat(summaries(reminderPlanner.missed(agenda, at(9)))).containsExactly(
            "2026-12-18T08:00 parcel",
            "2026-12-13T08:00 gift",
            "2026-12-18T08:00 late",
        )
    }

    @Test
    fun remindsManyTimesADayAndKeepsTheNightQuiet() {
        val parcel = agendaSamples.task("parcel", 0)
            .copy(due = TaskDue(today, LocalTime.of(20, 0)), reminder = agendaSamples.byTheClock(60, 60))
        val night = QuietHours(LocalTime.of(22, 0), LocalTime.of(8, 0))
        val agenda = agendaSamples.agenda(parcel).copy(quietHours = night)

        val coming = reminderPlanner.coming(agenda, at(19))

        assertThat(summaries(coming).take(4)).containsExactly(
            "2026-12-18T20:00 parcel",
            "2026-12-18T21:00 parcel",
            "2026-12-19T08:00 parcel",
            "2026-12-19T09:00 parcel",
        )
        assertThat(coming.map { notice -> notice.kind }).containsOnly(NoticeKind.TASK)
    }

    @Test
    fun neverCrowdsOutOtherTasksWithFrequentReminders() {
        val frequent = agendaSamples.task("frequent", 0)
            .copy(due = TaskDue(today, LocalTime.of(8, 0)), reminder = agendaSamples.byTheClock(null, 5))
        val agenda = agendaSamples.agenda(frequent, agendaSamples.reminded("dentist", 2))

        val coming = reminderPlanner.coming(agenda, at(9))

        assertThat(summaries(coming)).contains("2026-12-20T08:00 dentist")
        assertThat(coming.size).isLessThanOrEqualTo(200)
        assertThat(coming).isSortedAccordingTo(compareBy { notice -> notice.moment })
    }
}
