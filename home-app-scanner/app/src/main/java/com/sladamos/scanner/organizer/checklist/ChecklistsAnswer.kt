package com.sladamos.scanner.organizer.checklist

import com.sladamos.scanner.organizer.AgendaStatus

data class ChecklistsAnswer(val status: AgendaStatus, val checklists: List<Checklist>)
