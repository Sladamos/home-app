package com.sladamos.scanner.organizer

import java.time.LocalDate

data class AgendaDay(val date: LocalDate, val tasks: List<AgendaTask>, val done: List<DoneTask>)
