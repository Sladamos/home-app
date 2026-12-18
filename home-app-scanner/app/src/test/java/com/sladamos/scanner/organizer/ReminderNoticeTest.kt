package com.sladamos.scanner.organizer

import java.time.LocalTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ReminderNoticeTest {

    private val today = AgendaSamples().today
    private val parcel = NoticeTask("parcel", "Paczka", TaskDue(today, null))
    private val power = NoticeTask("power", "Prąd", TaskDue(today, LocalTime.of(18, 0)))
    private val notice = ReminderNotice(NoticeKind.MANY, today.atTime(9, 0), listOf(parcel, power))

    @Test
    fun keepsOnlyTasksThatStillWaitForTheSameMoment() {
        val moved = power.copy(due = TaskDue(today.plusDays(1), LocalTime.of(18, 0)))

        assertThat(notice.only(listOf(parcel.copy(title = "Paczka z lockera"), moved))?.tasks).containsExactly(parcel)
        assertThat(notice.only(listOf(moved))).isNull()
    }

    @Test
    fun leavesOutAnAnsweredTask() {
        assertThat(notice.without("parcel")?.tasks).containsExactly(power)
        assertThat(notice.copy(tasks = listOf(power)).without("power")).isNull()
    }
}
