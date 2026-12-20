package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;

public record AddNoteDrawingCommand(NoteDrawingId id, NoteDrawingContent content) {}
