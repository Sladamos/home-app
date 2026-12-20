package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageTarget;

public record MoveNotePageCommand(NotePageId id, NotePageTarget target) {}
