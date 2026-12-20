package com.sladamos.scanner.organizer.checklist

class ChangedChecklists {

    fun after(checklists: List<Checklist>, checklistChanges: List<ChecklistChange>): List<Checklist> {
        val (itemChanges, moves) = checklistChanges.partition { change -> change.kind == ChecklistChangeKind.ITEMS }
        val lastMoves = moves.associate { move -> move.checklistId to move.kind }
        return checklists
            .filterNot { checklist -> lastMoves[checklist.id] == ChecklistChangeKind.ARCHIVED }
            .map { checklist -> changed(checklist, itemChanges) }
    }

    private fun changed(checklist: Checklist, checklistChanges: List<ChecklistChange>): Checklist {
        val itemChanges = checklistChanges
            .filter { checklistChange -> checklistChange.checklistId == checklist.id }
            .flatMap { checklistChange -> checklistChange.items }
        val items = itemChanges.fold(checklist.items) { changed, itemChange -> itemsAfter(changed, itemChange) }
        return checklist.copy(items = items)
    }

    private fun itemsAfter(items: List<ChecklistItem>, itemChange: ChecklistItemChange): List<ChecklistItem> {
        if (items.any { checklistItem -> checklistItem.id == itemChange.id }) {
            return items.map { checklistItem -> itemAfter(checklistItem, itemChange) }
        }
        val text = itemChange.text ?: return items
        return items + ChecklistItem(itemChange.id, text, itemChange.checked)
    }

    private fun itemAfter(checklistItem: ChecklistItem, itemChange: ChecklistItemChange): ChecklistItem {
        if (checklistItem.id != itemChange.id) {
            return checklistItem
        }
        return checklistItem.copy(text = itemChange.text ?: checklistItem.text, checked = itemChange.checked)
    }
}
