package com.sladamos.organizer.api.request;

import com.sladamos.organizer.domain.note.NoteColour;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PutOrganizerStickyNoteRequest")
public record PutStickyNoteRequest(String text, NoteColour colour) {}
