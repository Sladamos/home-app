package com.sladamos.scanner.organizer.checklist

data class ChecklistStep(
    val kind: ChecklistChangeKind,
    val checklistId: String,
    val items: List<ChecklistItemChange>,
)
