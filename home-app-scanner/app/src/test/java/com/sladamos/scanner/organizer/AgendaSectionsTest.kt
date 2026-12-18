package com.sladamos.scanner.organizer

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AgendaSectionsTest {

    private val agendaSamples = AgendaSamples()
    private val today = agendaSamples.today
    private val late = agendaSamples.task("late", -1)
    private val parcel = agendaSamples.task("parcel", 0)
    private val dentist = agendaSamples.task("dentist", 1)
    private val tap = agendaSamples.undated("tap")
    private val book = DoneTask("c1", "book", "Książka")

    @Test
    fun splitsTasksByDay() {
        val agendaSections = AgendaSections(agendaSamples.agenda(late, parcel, dentist, tap), today)

        assertThat(agendaSections.overdue).containsExactly(late)
        assertThat(agendaSections.undated).containsExactly(tap)
        assertThat(agendaSections.days).containsExactly(
            AgendaDay(today, listOf(parcel), emptyList()),
            AgendaDay(today.plusDays(1), listOf(dentist), emptyList()),
        )
    }

    @Test
    fun showsTodayWhenEverythingIsAlreadyDone() {
        val agenda = agendaSamples.agenda(dentist).copy(doneToday = listOf(book))

        val days = AgendaSections(agenda, today).days

        assertThat(days.first()).isEqualTo(AgendaDay(today, emptyList(), listOf(book)))
        assertThat(days.last().done).isEmpty()
    }
}
