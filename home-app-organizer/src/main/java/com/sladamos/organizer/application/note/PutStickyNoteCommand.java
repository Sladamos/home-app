package com.sladamos.organizer.application.note;

import com.sladamos.organizer.domain.note.StickyNoteContent;
import com.sladamos.organizer.domain.note.StickyNoteId;

public record PutStickyNoteCommand(StickyNoteId id, StickyNoteContent content) {}
