package com.sladamos.scanner.organizer.checklist

import java.time.LocalDate

data class ChecklistChange(
    val projectUrl: String,
    val kind: ChecklistChangeKind,
    val checklistId: String,
    val items: List<ChecklistItemChange>,
    val changedOn: LocalDate,
)
