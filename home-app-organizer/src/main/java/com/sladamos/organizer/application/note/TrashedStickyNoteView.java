package com.sladamos.organizer.application.note;

import com.sladamos.organizer.domain.note.NoteColour;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "OrganizerTrashedStickyNoteView",
        requiredProperties = {"id", "text", "colour", "trashedOn", "purgedOn"})
public record TrashedStickyNoteView(UUID id, String text, NoteColour colour, LocalDate trashedOn, LocalDate purgedOn) {}
