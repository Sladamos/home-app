package com.sladamos.scanner.organizer.note

import java.time.LocalDate

data class NoteChange(
    val projectUrl: String,
    val kind: NoteChangeKind,
    val stickyNote: StickyNote,
    val seenText: String?,
    val changedOn: LocalDate,
)
