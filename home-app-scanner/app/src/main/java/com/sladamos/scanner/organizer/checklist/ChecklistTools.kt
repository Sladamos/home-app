package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.organizer.OrganizerSendingSchedule
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher

class ChecklistTools(
    val checklistStore: ChecklistStore,
    val checklistRelay: ChecklistRelay,
    val organizerSendingSchedule: OrganizerSendingSchedule,
    val today: () -> LocalDate,
    val networkDispatcher: CoroutineDispatcher,
)
