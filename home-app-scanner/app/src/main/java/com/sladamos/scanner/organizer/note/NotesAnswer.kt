package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.organizer.AgendaStatus

data class NotesAnswer(val status: AgendaStatus, val stickyNotes: List<StickyNote>)
