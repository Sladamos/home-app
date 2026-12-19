package com.sladamos.scanner.organizer

import java.time.LocalTime

data class Agenda(
    val reminderHour: LocalTime,
    val quietHours: QuietHours?,
    val tasks: List<AgendaTask>,
    val doneToday: List<DoneTask>,
    val waiting: List<WaitingSentence>,
)
