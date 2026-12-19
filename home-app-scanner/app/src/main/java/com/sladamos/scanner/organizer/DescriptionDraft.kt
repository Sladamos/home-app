package com.sladamos.scanner.organizer

data class DescriptionDraft(
    val taskId: String,
    val title: String,
    val opened: String,
    val text: String,
    val problem: Int?,
) {

    val changed = text.trim() != opened.trim()
}
