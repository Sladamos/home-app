package com.sladamos.scanner.organizer.note

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sladamos.scanner.organizer.AgendaView

class NotesState {

    var shownNotes by mutableStateOf(emptyList<ShownNote>())

    var agendaView by mutableStateOf(AgendaView.LOADING)

    var notice by mutableStateOf<Int?>(null)

    var draft by mutableStateOf<NoteDraft?>(null)

    var toast by mutableStateOf<NoteToast?>(null)
}
