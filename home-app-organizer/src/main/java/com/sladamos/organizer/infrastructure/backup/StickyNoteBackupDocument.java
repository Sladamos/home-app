package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.domain.note.NoteColour;
import java.time.LocalDate;
import java.util.UUID;

public record StickyNoteBackupDocument(
        UUID id, String text, NoteColour colour, long position, LocalDate addedOn, LocalDate trashedOn) {}
