package com.sladamos.scanner.organizer.note

class NotesOnBoard {

    private data class Place(val stickyNote: StickyNote, val settled: Boolean)

    fun shown(stickyNotes: List<StickyNote>, noteChanges: List<NoteChange>): List<ShownNote> {
        val start = stickyNotes.map { stickyNote -> Place(stickyNote, false) }
        val places = noteChanges.fold(start) { changed, noteChange -> after(changed, noteChange) }
        val waiting = noteChanges.map { noteChange -> noteChange.stickyNote.id }.toSet()
        return places.filterNot { place -> place.settled }
            .map { place -> ShownNote(place.stickyNote, place.stickyNote.id in waiting) }
    }

    private fun after(places: List<Place>, noteChange: NoteChange): List<Place> {
        val changed = noteChange.stickyNote
        val settled = noteChange.kind == NoteChangeKind.SETTLED
        val known = places.any { place -> place.stickyNote.id == changed.id }
        if (!known) {
            return listOf(Place(changed, settled)) + places
        }
        return places.map { place ->
            if (place.stickyNote.id == changed.id) Place(changed, settled) else place
        }
    }
}
