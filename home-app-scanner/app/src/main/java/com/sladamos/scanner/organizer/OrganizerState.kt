package com.sladamos.scanner.organizer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate

class OrganizerState(today: LocalDate) {

    var text by mutableStateOf("")

    var description by mutableStateOf("")

    var describing by mutableStateOf<DescriptionDraft?>(null)

    var today by mutableStateOf(today)

    var agendaView by mutableStateOf(AgendaView.LOADING)

    var agenda by mutableStateOf<Agenda?>(null)

    var sentences by mutableStateOf(emptyList<WrittenSentence>())

    var notice by mutableStateOf<OrganizerNotice?>(null)

    var toast by mutableStateOf<OrganizerToast?>(null)

    var changing by mutableStateOf(false)
}
