package com.sladamos.scanner.organizer

import java.time.LocalDateTime
import kotlinx.coroutines.CoroutineDispatcher

class OrganizerTools(
    val organizerStore: OrganizerStore,
    val organizerRelay: OrganizerRelay,
    val organizerSendingSchedule: OrganizerSendingSchedule,
    val agendaListener: AgendaListener,
    val now: () -> LocalDateTime,
    val networkDispatcher: CoroutineDispatcher,
)
