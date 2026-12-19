package com.sladamos.scanner.organizer.note

data class NoteDraft(val opened: StickyNote?, val text: String, val colour: NoteColour) {

    private val longestText = 1000

    fun written(newText: String): NoteDraft = copy(text = newText.take(longestText))

    fun changed(): Boolean {
        if (opened == null) {
            return text.isNotBlank()
        }
        return text.trim() != opened.text || colour != opened.colour
    }
}
