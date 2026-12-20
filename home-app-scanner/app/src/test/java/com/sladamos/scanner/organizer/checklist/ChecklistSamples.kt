package com.sladamos.scanner.organizer.checklist

import java.time.LocalDate

class ChecklistSamples {

    val url = "https://abc.supabase.co"
    val today: LocalDate = LocalDate.of(2026, 12, 20)
    val towel = ChecklistItem("towel", "Ręcznik", true)
    val goggles = ChecklistItem("goggles", "Okulary", false)
    val flipFlops = ChecklistItem("flip-flops", "Klapki", false)
    val pool = Checklist("pool", "Na basen", ChecklistKind.REUSABLE, listOf(towel, goggles, flipFlops))
    val shopping =
        Checklist("shopping", "Zakupy", ChecklistKind.ONE_TIME, listOf(ChecklistItem("board", "Deska", false)))

    fun ticked(checklistId: String, vararg itemIds: String): ChecklistChange {
        return changeOf(checklistId, itemIds.map { itemId -> ChecklistItemChange(itemId, null, true) })
    }

    fun added(checklistId: String, checklistItem: ChecklistItem): ChecklistChange {
        val itemChange = ChecklistItemChange(checklistItem.id, checklistItem.text, checklistItem.checked)
        return changeOf(checklistId, listOf(itemChange))
    }

    fun moved(checklistId: String, kind: ChecklistChangeKind): ChecklistChange {
        return ChecklistChange(url, kind, checklistId, emptyList(), today)
    }

    private fun changeOf(checklistId: String, items: List<ChecklistItemChange>): ChecklistChange {
        return ChecklistChange(url, ChecklistChangeKind.ITEMS, checklistId, items, today)
    }
}
