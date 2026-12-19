package com.sladamos.scanner.organizer.note

import com.sladamos.scanner.organizer.OrganizerSendingSchedule
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher

class NotesTools(
    val notesStore: NotesStore,
    val notesRelay: NotesRelay,
    val organizerSendingSchedule: OrganizerSendingSchedule,
    val today: () -> LocalDate,
    val networkDispatcher: CoroutineDispatcher,
)
