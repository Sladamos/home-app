package com.sladamos.scanner.organizer.checklist

data class Checklist(
    val id: String,
    val name: String,
    val kind: ChecklistKind,
    val items: List<ChecklistItem>,
) {

    fun waitingItems(): List<ChecklistItem> = items.filterNot { checklistItem -> checklistItem.checked }

    fun checkedItems(): List<ChecklistItem> = items.filter { checklistItem -> checklistItem.checked }

    fun finished(): Boolean = items.isNotEmpty() && waitingItems().isEmpty()
}
