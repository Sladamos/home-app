package com.sladamos.scanner.organizer.checklist

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sladamos.scanner.organizer.AgendaView

class ChecklistsState {

    var checklists by mutableStateOf(emptyList<Checklist>())
    var waitingItems by mutableStateOf(emptySet<String>())
    var agendaView by mutableStateOf(AgendaView.LOADING)
    var notice by mutableStateOf<Int?>(null)
    var toast by mutableStateOf<ChecklistToast?>(null)
}
