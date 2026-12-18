package com.sladamos.scanner.organizer

import java.time.LocalDate

data class OrganizerToast(val text: Int, val date: LocalDate?, val undo: TaskOperation?)
