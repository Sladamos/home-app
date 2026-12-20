package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;

public record BackedUpNoteDrawing(NoteDrawingId id, NoteDrawingContent content) {}
